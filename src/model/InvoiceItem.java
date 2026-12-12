package model;

import exceptions.HospitalException;
import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/** An immutable line item belonging to an invoice. */
public final class InvoiceItem implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String description;
    private final int quantity;
    private final BigDecimal unitPrice;

    public InvoiceItem(String description, int quantity, BigDecimal unitPrice) {
        if (description == null || description.trim().isEmpty()) {
            throw new HospitalException("Invoice item description is required.");
        }
        if (quantity <= 0) throw new HospitalException("Item quantity must be greater than zero.");
        if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new HospitalException("Unit price cannot be null or negative.");
        }
        this.description = description.trim();
        this.quantity = quantity;
        this.unitPrice = unitPrice.setScale(2, RoundingMode.HALF_UP);
    }

    public String getDescription() { return description; }
    public int getQuantity() { return quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }

    public BigDecimal amount() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
    }
}
