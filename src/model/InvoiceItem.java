package model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** An immutable line item belonging to an invoice. */
public final class InvoiceItem implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String description;
    private final int quantity;
    private final BigDecimal unitPrice;

    public InvoiceItem(String description, int quantity, BigDecimal unitPrice) {
        if (description == null || description.trim().isEmpty()) {
            throw new IllegalArgumentException("Invoice item description is required.");
        }
        if (quantity <= 0) throw new IllegalArgumentException("Item quantity must be greater than zero.");
        String priceError = priceError(unitPrice, "Unit price");
        if (priceError != null) throw new IllegalArgumentException(priceError);
        this.description = description.trim();
        this.quantity = quantity;
        this.unitPrice = unitPrice.setScale(2, RoundingMode.HALF_UP);
    }

    public static String priceError(BigDecimal price, String field) {
        return price == null || price.signum() < 0 ? field + " cannot be null or negative." : null;
    }

    public String getDescription() { return description; }
    public int getQuantity() { return quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }

    public BigDecimal amount() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
    }
}
