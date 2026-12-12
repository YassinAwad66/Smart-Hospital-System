package model;

import exceptions.HospitalException;
import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/** Immutable record of a payment made against an invoice. */
public final class Payment implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String reference;
    private final BigDecimal amount;
    private final String method;
    private final LocalDate date;

    public Payment(String reference, BigDecimal amount, String method, LocalDate date) {
        if (reference == null || reference.trim().isEmpty())
            throw new HospitalException("Payment reference is required.");
        if (amount == null)
            throw new HospitalException("Payment amount must be greater than zero.");
        BigDecimal roundedAmount = amount.setScale(2, RoundingMode.HALF_UP);
        if (roundedAmount.signum() <= 0)
            throw new HospitalException("Payment amount must be greater than zero after rounding.");
        if (method == null || method.trim().isEmpty())
            throw new HospitalException("Payment method is required.");
        if (date == null) throw new HospitalException("Payment date is required.");
        this.reference = reference.trim();
        this.amount = roundedAmount;
        this.method = method.trim();
        this.date = date;
    }

    public String getReference() { return reference; }
    public BigDecimal getAmount() { return amount; }
    public String getMethod() { return method; }
    public LocalDate getDate() { return date; }
}
