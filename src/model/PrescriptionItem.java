package model;

import java.io.Serializable;

/** One medication line in a prescription. */
public final class PrescriptionItem implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String medicationId;
    private final int quantity;
    private final int dispensed;
    private final String dosage;
    private final String frequency;
    private final String duration;
    private final String instructions;

    public PrescriptionItem(String medicationId, int quantity, String dosage,
                            String frequency, String duration, String instructions) {
        this.medicationId = requireText(medicationId, "Medication ID");
        if (quantity <= 0) throw new IllegalArgumentException("Prescription quantity must be greater than zero.");
        this.quantity = quantity;
        this.dosage = requireText(dosage, "Dosage");
        this.frequency = requireText(frequency, "Frequency");
        this.duration = requireText(duration, "Duration");
        this.instructions = instructions == null ? "" : instructions.trim();
        this.dispensed = 0;
    }

    public static PrescriptionItem restore(String medicationId, int quantity, int dispensed,
                                           String dosage, String frequency, String duration,
                                           String instructions) {
        PrescriptionItem item = new PrescriptionItem(medicationId, quantity, dosage,
                frequency, duration, instructions);
        if (dispensed < 0 || dispensed > quantity)
            throw new IllegalArgumentException("Dispensed quantity is outside the prescription quantity.");
        return new PrescriptionItem(item, dispensed);
    }

    private PrescriptionItem(PrescriptionItem item, int dispensed) {
        this.medicationId = item.medicationId;
        this.quantity = item.quantity;
        this.dispensed = dispensed;
        this.dosage = item.dosage;
        this.frequency = item.frequency;
        this.duration = item.duration;
        this.instructions = item.instructions;
    }

    public String getMedicationId() { return medicationId; }
    public int getQuantity() { return quantity; }
    public int getDispensed() { return dispensed; }
    public String getDosage() { return dosage; }
    public String getFrequency() { return frequency; }
    public String getDuration() { return duration; }
    public String getInstructions() { return instructions; }

    public int remaining() { return quantity - dispensed; }

    PrescriptionItem withAdditionalDispensed(int quantityToDispense) {
        if (quantityToDispense <= 0)
            throw new IllegalArgumentException("Dispensed quantity must be greater than zero.");
        if (quantityToDispense > remaining())
            throw new IllegalArgumentException("Dispensed quantity exceeds the remaining prescription quantity.");
        return new PrescriptionItem(this, dispensed + quantityToDispense);
    }

    private static String requireText(String value, String field) {
        if (value == null || value.trim().isEmpty())
            throw new IllegalArgumentException(field + " is required.");
        return value.trim();
    }
}
