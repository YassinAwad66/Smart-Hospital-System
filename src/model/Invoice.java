package model;

import validation.Validator;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import service.IdGenerator;

/** Invoice aggregate. Construction is performed through the nested Builder. */
public final class Invoice implements Identifiable, Serializable {
    private static final long serialVersionUID = 1L;
    public enum State { UNPAID, PARTIALLY_PAID, PAID, CANCELLED }

    private final String id;
    private final String patientId;
    private final List<InvoiceItem> items;
    private final List<Payment> payments;
    private DiscountPolicy discountPolicy;
    private String cancellationReason;
    private LocalDate cancelledOn;

    private Invoice(Builder builder) {
        this.id = builder.id;
        this.patientId = builder.patientId;
        this.items = new ArrayList<>(builder.items);
        this.payments = new ArrayList<>();
        this.discountPolicy = builder.discountPolicy;
    }

    private Invoice(Invoice original) {
        this.id = original.id;
        this.patientId = original.patientId;
        this.items = new ArrayList<>(original.items);
        this.payments = new ArrayList<>(original.payments);
        this.discountPolicy = original.discountPolicy;
        this.cancellationReason = original.cancellationReason;
        this.cancelledOn = original.cancelledOn;
    }

    /** Copies the editable lists while retaining the invoice identity. */
    public Invoice copy() {
        return new Invoice(this);
    }

    public static Invoice restore(String id, String patientId, List<InvoiceItem> items,
                                  List<Payment> payments, DiscountPolicy discountPolicy,
                                  String cancellationReason, LocalDate cancelledOn) {
        Builder builder = new Builder(id, patientId).discount(discountPolicy);
        items.forEach(builder::addItem);
        Invoice invoice = builder.build();
        invoice.payments.addAll(payments);
        invoice.cancellationReason = cancellationReason;
        invoice.cancelledOn = cancelledOn;
        return invoice;
    }

    @Override public String getId() { return id; }
    public String getPatientId() { return patientId; }
    public List<InvoiceItem> getItems() { return Collections.unmodifiableList(items); }
    public List<Payment> getPayments() { return Collections.unmodifiableList(payments); }
    public DiscountPolicy getDiscountPolicy() { return discountPolicy; }
    public String getCancellationReason() { return cancellationReason; }
    public LocalDate getCancelledOn() { return cancelledOn; }

    public boolean isCancelled() { return cancelledOn != null; }

    public boolean canCancel() { return !isCancelled() && payments.isEmpty(); }

    public void cancel(String reason) {
        requireActive();
        if (!canCancel())
            throw new IllegalArgumentException("An invoice with recorded payments cannot be cancelled.");
        if (reason == null || reason.isBlank())
            throw new IllegalArgumentException("Enter a reason for cancelling the invoice.");
        cancellationReason = reason.strip();
        cancelledOn = LocalDate.now();
    }

    public String discountError(DiscountPolicy policy) {
        return Validator.firstError(activeError(), balanceError(subtotal(), policy));
    }

    public void setDiscountPolicy(DiscountPolicy policy) {
        requireValid(discountError(policy));
        this.discountPolicy = policy;
    }

    public String itemError(InvoiceItem item) {
        if (item == null) return "Invoice item is required.";
        return Validator.firstError(activeError(), balanceError(subtotal().add(item.amount()), discountPolicy));
    }

    public void addItem(InvoiceItem item) {
        requireValid(itemError(item));
        items.add(item);
    }

    public BigDecimal subtotal() {
        BigDecimal result = BigDecimal.ZERO;
        for (InvoiceItem item : items) result = result.add(item.amount());
        return money(result);
    }

    public BigDecimal discount() {
        return discountFor(subtotal(), discountPolicy);
    }

    private static BigDecimal discountFor(BigDecimal subtotal, DiscountPolicy policy) {
        BigDecimal result = policy.apply(subtotal);
        if (result == null || result.compareTo(BigDecimal.ZERO) < 0)
            throw new IllegalArgumentException("Discount policy returned an invalid discount.");
        return money(result.min(subtotal));
    }

    private String balanceError(BigDecimal subtotal, DiscountPolicy policy) {
        if (policy == null) return "Discount policy is required.";
        BigDecimal discount = policy.apply(subtotal);
        String error = InvoiceItem.priceError(discount, "Discount");
        if (error != null) return error;
        BigDecimal newTotal = subtotal.subtract(money(discount.min(subtotal)));
        return newTotal.compareTo(paid()) < 0 ? "Invoice total cannot be lower than the amount already paid." : null;
    }

    public BigDecimal total() {
        BigDecimal subtotal = subtotal();
        return subtotal.subtract(discountFor(subtotal, discountPolicy));
    }

    public BigDecimal paid() {
        BigDecimal result = BigDecimal.ZERO;
        for (Payment payment : payments) result = result.add(payment.getAmount());
        return money(result);
    }

    public BigDecimal remaining() {
        return money(isCancelled() ? BigDecimal.ZERO : total().subtract(paid()).max(BigDecimal.ZERO));
    }

    public State getState() {
        if (isCancelled()) return State.CANCELLED;
        if (remaining().signum() == 0) return State.PAID;
        return paid().signum() == 0 ? State.UNPAID : State.PARTIALLY_PAID;
    }

    public String paymentError(Payment payment) {
        if (payment == null) return "Payment is required.";
        String error = Validator.firstError(activeError(), Validator.positive(payment.getAmount(), "Payment amount"));
        if (error != null) return error;
        if (payments.stream().anyMatch(existing -> existing.getReference().equals(payment.getReference()))) {
            return "Duplicate payment reference: " + payment.getReference();
        }
        return payment.getAmount().compareTo(remaining()) > 0
                ? "Payment cannot exceed the remaining invoice balance." : null;
    }

    public void addPayment(Payment payment) {
        requireValid(paymentError(payment));
        payments.add(payment);
    }

    private String activeError() {
        return isCancelled() ? "This invoice has been cancelled." : null;
    }

    private void requireActive() {
        requireValid(activeError());
    }

    private static void requireValid(String error) {
        if (error != null) throw new IllegalArgumentException(error);
    }

    private static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    public static final class Builder {
        private final String id;
        private final String patientId;
        private final List<InvoiceItem> items = new ArrayList<>();
        private DiscountPolicy discountPolicy = new DiscountPolicy.NoDiscount();

        public Builder(String patientId) { this(IdGenerator.next("INV"), patientId); }
        public Builder(String id, String patientId) {
            if (id == null || id.trim().isEmpty()) throw new IllegalArgumentException("Invoice ID is required.");
            if (patientId == null || patientId.trim().isEmpty()) throw new IllegalArgumentException("Patient ID is required.");
            this.id = id.trim();
            this.patientId = patientId.trim();
        }
        public Builder addItem(InvoiceItem item) {
            if (item == null) throw new IllegalArgumentException("Invoice item cannot be null.");
            items.add(item);
            return this;
        }
        public Builder discount(DiscountPolicy policy) {
            if (policy == null) throw new IllegalArgumentException("Discount policy is required.");
            this.discountPolicy = policy;
            return this;
        }
        public Invoice build() {
            if (items.isEmpty()) throw new IllegalArgumentException("An invoice must contain at least one item.");
            Invoice invoice = new Invoice(this);
            invoice.total(); // Validate the selected discount before returning the invoice.
            return invoice;
        }
    }
}
