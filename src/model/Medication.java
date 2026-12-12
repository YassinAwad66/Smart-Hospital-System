package model;

import exceptions.HospitalException;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Objects;

/** Represents a medication stored in the hospital pharmacy inventory. */
public class Medication implements Identifiable, Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private String name;
    private String category;
    private int stock;
    private int reorderLevel;
    private BigDecimal price;

    public Medication(String id, String name, String category, int stock,
                      int reorderLevel, BigDecimal price) {
        this.id = requireText(id, "Medication ID");
        setName(name);
        setCategory(category);
        setStock(stock);
        setReorderLevel(reorderLevel);
        setPrice(price);
    }

    @Override
    public String getId() { return id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public int getStock() { return stock; }
    public int getReorderLevel() { return reorderLevel; }
    public BigDecimal getPrice() { return price; }

    public void setName(String name) { this.name = requireText(name, "Medication name"); }
    public void setCategory(String category) { this.category = requireText(category, "Medication category"); }

    public void setStock(int stock) {
        if (stock < 0) throw new HospitalException("Stock cannot be negative.");
        this.stock = stock;
    }

    public void setReorderLevel(int reorderLevel) {
        if (reorderLevel < 0) throw new HospitalException("Reorder level cannot be negative.");
        this.reorderLevel = reorderLevel;
    }

    public void setPrice(BigDecimal price) {
        if (price == null || price.signum() < 0)
            throw new HospitalException("Medication price cannot be negative or null.");
        this.price = price;
    }

    public boolean isLowStock() { return stock <= reorderLevel; }

    public void addStock(int quantity) {
        if (quantity <= 0) throw new HospitalException("Added stock quantity must be greater than zero.");
        stock = Math.addExact(stock, quantity);
    }

    public void removeStock(int quantity) {
        if (quantity <= 0) throw new HospitalException("Removed stock quantity must be greater than zero.");
        if (quantity > stock) throw new HospitalException("Insufficient medication stock.");
        stock -= quantity;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.trim().isEmpty())
            throw new HospitalException(field + " is required.");
        return value.trim();
    }
}
