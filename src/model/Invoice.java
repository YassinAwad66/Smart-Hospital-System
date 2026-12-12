package model;

import exceptions.HospitalException;
import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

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
            throw new HospitalException("An invoice with recorded payments cannot be cancelled.");
        if (reason == null || reason.isBlank())
            throw new HospitalException("Enter a reason for cancelling the invoice.");
        cancellationReason = reason.strip();
        cancelledOn = LocalDate.now();
    }

    public void setDiscountPolicy(DiscountPolicy policy) {
        requireActive();
        if (policy == null) throw new HospitalException("Discount policy is required.");
        checkNewTotal(subtotal(), policy);
        this.discountPolicy = policy;
    }

    public void addItem(InvoiceItem item) {
        requireActive();
        if (item == null) throw new HospitalException("Invoice item cannot be null.");
        checkNewTotal(subtotal().add(item.amount()), discountPolicy);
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
            throw new HospitalException("Discount policy returned an invalid discount.");
        return money(result.min(subtotal));
    }

    private void checkNewTotal(BigDecimal subtotal, DiscountPolicy policy) {
        BigDecimal newTotal = subtotal.subtract(discountFor(subtotal, policy));
        if (newTotal.compareTo(paid()) < 0)
            throw new HospitalException("Invoice total cannot be lower than the amount already paid.");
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

    public void addPayment(Payment payment) {
        requireActive();
        if (payment == null) throw new HospitalException("Payment cannot be null.");
        if (payment.getAmount().signum() <= 0)
            throw new HospitalException("Payment amount must be greater than zero.");
        for (Payment existing : payments) {
            if (existing.getReference().equals(payment.getReference()))
                throw new HospitalException("Duplicate payment reference: " + payment.getReference());
        }
        if (payment.getAmount().compareTo(remaining()) > 0)
            throw new HospitalException("Payment cannot exceed the remaining invoice balance.");
        payments.add(payment);
    }

    private void requireActive() {
        if (isCancelled()) throw new HospitalException("This invoice has been cancelled.");
    }

    private static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    public static final class Builder {
        private final String id;
        private final String patientId;
        private final List<InvoiceItem> items = new ArrayList<>();
        private DiscountPolicy discountPolicy = new DiscountPolicy.NoDiscount();

        public Builder(String patientId) { this(UUID.randomUUID().toString(), patientId); }
        public Builder(String id, String patientId) {
            if (id == null || id.trim().isEmpty()) throw new HospitalException("Invoice ID is required.");
            if (patientId == null || patientId.trim().isEmpty()) throw new HospitalException("Patient ID is required.");
            this.id = id.trim();
            this.patientId = patientId.trim();
        }
        public Builder addItem(InvoiceItem item) {
            if (item == null) throw new HospitalException("Invoice item cannot be null.");
            items.add(item);
            return this;
        }
        public Builder discount(DiscountPolicy policy) {
            if (policy == null) throw new HospitalException("Discount policy is required.");
            this.discountPolicy = policy;
            return this;
        }
        public Invoice build() {
            if (items.isEmpty()) throw new HospitalException("An invoice must contain at least one item.");
            Invoice invoice = new Invoice(this);
            invoice.total(); // Validate the selected discount before returning the invoice.
            return invoice;
        }
    }
}
