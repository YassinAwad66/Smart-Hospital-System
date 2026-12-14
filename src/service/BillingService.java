package service;

import data.Repository;
import exceptions.HospitalException;
import model.DiscountPolicy;
import model.Invoice;
import model.InvoiceItem;
import model.Payment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public final class BillingService {
    private final Repository<Invoice> invoices;

    public BillingService(Repository<Invoice> invoices) {
        this.invoices = Objects.requireNonNull(invoices, "Invoice repository is required.");
    }

    /**
     * Uses the visit ID as the invoice ID so later charges can be added
     * to the correct visit, even when a patient has multiple invoices.
     */
    public Invoice createInvoice(String visitId, String patientId, BigDecimal consultationFee,
                                 List<InvoiceItem> additionalServices) {
        String invoiceId = requireId(visitId, "Visit ID");
        if (invoices.findById(invoiceId) != null) {
            throw new HospitalException("An invoice already exists for this visit.");
        }
        if (additionalServices == null) {
            throw new HospitalException("An additional services list is required.");
        }

        Invoice.Builder builder = new Invoice.Builder(invoiceId, patientId)
                .addItem(new InvoiceItem("Consultation", 1, consultationFee));
        for (InvoiceItem item : additionalServices) {
            builder.addItem(item);
        }
        return saveAndCopy(builder.build());
    }

    public Invoice findById(String invoiceId) {
        Invoice invoice = invoices.findById(requireId(invoiceId, "Invoice ID"));
        return invoice == null ? null : invoice.copy();
    }

    public Invoice addItem(String invoiceId, InvoiceItem item) {
        Invoice invoice = requireInvoice(invoiceId);
        invoice.addItem(item);
        return saveAndCopy(invoice);
    }

    /** Adds the charges from one dispensing operation in a single invoice save. */
    void addDispensingCharges(String invoiceId, List<InvoiceItem> charges) {
        Invoice invoice = requireInvoice(invoiceId);
        for (InvoiceItem charge : charges) {
            invoice.addItem(charge);
        }
        invoices.save(invoice);
    }

    public Invoice cancelInvoice(String invoiceId, String reason) {
        Invoice invoice = requireInvoice(invoiceId);
        invoice.cancel(reason);
        return saveAndCopy(invoice);
    }

    public Invoice applyDiscount(String invoiceId, DiscountPolicy policy) {
        Invoice invoice = requireInvoice(invoiceId);
        invoice.setDiscountPolicy(policy);
        return saveAndCopy(invoice);
    }

    public Invoice pay(String invoiceId, Payment payment) {
        Invoice invoice = requireInvoice(invoiceId);
        if (payment == null) {
            throw new HospitalException("Payment is required.");
        }
        String reference = payment.getReference();
        boolean referenceExists = invoices.findAll().stream()
                .flatMap(existing -> existing.getPayments().stream())
                .anyMatch(existing -> existing.getReference().equals(reference));
        if (referenceExists) {
            throw new HospitalException("Duplicate payment reference: " + reference);
        }
        invoice.addPayment(payment);
        return saveAndCopy(invoice);
    }

    public List<Invoice> unpaid() {
        return invoices.findAll().stream()
                .filter(invoice -> invoice.remaining().signum() > 0)
                .map(Invoice::copy)
                .toList();
    }

    public List<Invoice> allInvoices() {
        return invoices.findAll().stream().map(Invoice::copy).toList();
    }

    public List<Invoice> history(String patientId) {
        String id = requireId(patientId, "Patient ID");
        return invoices.findAll().stream()
                .filter(invoice -> invoice.getPatientId().equals(id))
                .map(Invoice::copy)
                .toList();
    }

    /** Returns the payments received between the two dates, inclusive. */
    public BigDecimal revenue(LocalDate from, LocalDate to) {
        if (from == null || to == null || from.isAfter(to)) {
            throw new HospitalException("A valid revenue date range is required.");
        }
        return invoices.findAll().stream()
                .flatMap(invoice -> invoice.getPayments().stream())
                .filter(payment -> !payment.getDate().isBefore(from) && !payment.getDate().isAfter(to))
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }

    private Invoice requireInvoice(String invoiceId) {
        Invoice invoice = findById(invoiceId);
        if (invoice == null) {
            throw new HospitalException("Invoice not found: " + invoiceId);
        }
        return invoice;
    }

    private Invoice saveAndCopy(Invoice invoice) {
        invoices.save(invoice);
        return invoice.copy();
    }

    private static String requireId(String id, String field) {
        if (id == null || id.isBlank()) {
            throw new HospitalException(field + " is required.");
        }
        return id.strip();
    }
    //added
    void rollbackNewInvoice(String invoiceId) {
    Invoice invoice = invoices.findById(invoiceId);

    if (invoice == null) {
        return;
    }

    if (!invoice.getPayments().isEmpty()) {
        throw new HospitalException(
                "Cannot roll back an invoice that already has payments.");
    }

    invoices.delete(invoiceId);
}
}
