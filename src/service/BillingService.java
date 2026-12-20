package service;

import data.Repository;
import exceptions.HospitalException;
import model.DiscountPolicy;
import model.Invoice;
import model.InvoiceItem;
import model.Payment;
import validation.Validator;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class BillingService {
    private final Repository<Invoice> invoices;

    public BillingService(Repository<Invoice> invoices) {
        this.invoices = Objects.requireNonNull(invoices, "Invoice repository is required.");
    }

    /** Original entry point for existing consultation callers with prevalidated data. */
    public synchronized Invoice createInvoice(String visitId, String patientId, BigDecimal consultationFee,
                                 List<InvoiceItem> additionalServices) {
        String error = invoiceCreationError(visitId, patientId, consultationFee, additionalServices);
        if (error != null) throw new IllegalArgumentException(error);
        return saveNewInvoice(visitId, patientId, consultationFee, additionalServices);
    }

    public synchronized String tryCreateInvoice(String visitId, String patientId, BigDecimal consultationFee,
                                   List<InvoiceItem> additionalServices) {
        String error = invoiceCreationError(visitId, patientId, consultationFee, additionalServices);
        if (error != null) return error;
        saveNewInvoice(visitId, patientId, consultationFee, additionalServices);
        return null;
    }

    private String invoiceCreationError(String visitId, String patientId, BigDecimal consultationFee,
                                        List<InvoiceItem> additionalServices) {
        String error = Validator.firstError(Validator.required(visitId, "Visit ID"),
                Validator.required(patientId, "Patient ID"),
                InvoiceItem.priceError(consultationFee, "Consultation fee"));
        if (error != null) return error;
        if (additionalServices == null || additionalServices.stream().anyMatch(Objects::isNull)) {
            return "Enter a valid list of additional services.";
        }
        return invoices.findById(visitId.strip()) == null ? null : "An invoice already exists for this visit.";
    }

    private Invoice saveNewInvoice(String visitId, String patientId, BigDecimal consultationFee,
                                   List<InvoiceItem> additionalServices) {
        Invoice.Builder builder = new Invoice.Builder(visitId.strip(), patientId)
                .addItem(new InvoiceItem("Consultation", 1, consultationFee));
        additionalServices.forEach(builder::addItem);
        Invoice invoice = builder.build();
        invoices.save(invoice);
        return invoice.copy();
    }

    public synchronized Invoice findById(String invoiceId) {
        if (Validator.required(invoiceId, "Invoice ID") != null) return null;
        Invoice invoice = invoices.findById(invoiceId.strip());
        return invoice == null ? null : invoice.copy();
    }

    public String addItem(String invoiceId, String description, int quantity, BigDecimal price) {
        String error = Validator.firstError(Validator.required(description, "Description"),
                Validator.positive(quantity, "Quantity"), InvoiceItem.priceError(price, "Unit price"));
        if (error != null) return error;
        return addItem(invoiceId, new InvoiceItem(description, quantity, price));
    }

    public synchronized String addItem(String invoiceId, InvoiceItem item) {
        Invoice invoice = findById(invoiceId);
        String error = activeInvoiceError(invoiceId, invoice);
        if (error != null) return error;
        error = prepareItems(invoice, Collections.singletonList(item));
        if (error != null) return error;
        return save(invoice);
    }

    String prepareItems(Invoice invoice, List<InvoiceItem> items) {
        for (InvoiceItem item : items) {
            String error = invoice.itemError(item);
            if (error != null) return error;
            invoice.addItem(item);
        }
        return null;
    }

    void saveDispensingCharges(Invoice preparedInvoice) {
        invoices.save(preparedInvoice);
    }

    public synchronized String cancelInvoice(String invoiceId, String reason) {
        String error = Validator.required(reason, "Cancellation reason");
        if (error != null) return error;
        Invoice invoice = findById(invoiceId);
        error = activeInvoiceError(invoiceId, invoice);
        if (error != null) return error;
        if (!invoice.canCancel()) {
            return "An invoice with recorded payments cannot be cancelled.";
        }
        invoice.cancel(reason);
        return save(invoice);
    }

    public synchronized String applyDiscount(String invoiceId, DiscountPolicy policy) {
        Invoice invoice = findById(invoiceId);
        String error = activeInvoiceError(invoiceId, invoice);
        if (error != null) return error;
        error = invoice.discountError(policy);
        if (error != null) return error;
        invoice.setDiscountPolicy(policy);
        return save(invoice);
    }

    public String applyPercentageDiscount(String invoiceId, BigDecimal percentage) {
        String error = DiscountPolicy.percentageError(percentage);
        if (error != null) return error;
        return applyDiscount(invoiceId, new DiscountPolicy.PercentDiscount(percentage));
    }

    public String applyFixedDiscount(String invoiceId, BigDecimal amount) {
        String error = DiscountPolicy.fixedError(amount);
        if (error != null) return error;
        return applyDiscount(invoiceId, new DiscountPolicy.FixedDiscount(amount));
    }

    public String pay(String invoiceId, String reference, BigDecimal amount,
                                         String method, LocalDate date) {
        BigDecimal rounded = amount == null ? null : amount.setScale(2, RoundingMode.HALF_UP);
        String error = Validator.firstError(Validator.required(reference, "Payment reference"),
                Validator.positive(rounded, "Payment amount"), Validator.required(method, "Payment method"));
        if (error != null) return error;
        if (date == null) return "Payment date is required.";
        return pay(invoiceId, new Payment(reference, rounded, method, date));
    }

    /** Keep the invoice read, reference check and save under the same service lock. */
    public synchronized String pay(String invoiceId, Payment payment) {
        Invoice invoice = findById(invoiceId);
        String error = activeInvoiceError(invoiceId, invoice);
        if (error != null) return error;
        error = invoice.paymentError(payment);
        if (error != null) return error;
        String reference = payment.getReference();
        boolean referenceExists = invoices.findAll().stream()
                .flatMap(existing -> existing.getPayments().stream())
                .anyMatch(existing -> existing.getReference().equals(reference));
        if (referenceExists) return "Duplicate payment reference: " + reference;
        invoice.addPayment(payment);
        return save(invoice);
    }

    public synchronized List<Invoice> unpaid() {
        return invoices.findAll().stream().filter(invoice -> invoice.remaining().signum() > 0)
                .map(Invoice::copy).toList();
    }

    public synchronized List<Invoice> allInvoices() {
        return invoices.findAll().stream().map(Invoice::copy).toList();
    }

    public synchronized List<Invoice> history(String patientId) {
        if (Validator.required(patientId, "Patient ID") != null) return List.of();
        return invoices.findAll().stream().filter(invoice -> invoice.getPatientId().equals(patientId.strip()))
                .map(Invoice::copy).toList();
    }

    /** Call Validator.dateRange before querying a range entered by the user. */
    public synchronized BigDecimal revenue(LocalDate from, LocalDate to) {
        String error = Validator.dateRange(from, to);
        if (error != null) throw new IllegalArgumentException(error);
        return invoices.findAll().stream().flatMap(invoice -> invoice.getPayments().stream())
                .filter(payment -> !payment.getDate().isBefore(from) && !payment.getDate().isAfter(to))
                .map(Payment::getAmount).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }

    synchronized void rollbackNewInvoice(String invoiceId) {
        Invoice invoice = invoices.findById(invoiceId);
        if (invoice == null) return;
        if (!invoice.getPayments().isEmpty()) {
            throw new HospitalException("Cannot roll back an invoice that already has payments.");
        }
        invoices.delete(invoiceId);
    }

    private String activeInvoiceError(String invoiceId, Invoice invoice) {
        String error = Validator.required(invoiceId, "Invoice ID");
        if (error != null) return error;
        if (invoice == null) return "Invoice not found: " + invoiceId;
        return invoice.isCancelled() ? "This invoice has been cancelled." : null;
    }

    private String save(Invoice invoice) {
        invoices.save(invoice);
        return null;
    }
}
