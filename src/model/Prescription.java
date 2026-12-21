package model;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Represents a doctor's prescription and its dispensing lifecycle. */
public class Prescription implements Identifiable, Serializable {
    private static final long serialVersionUID = 1L;

    public enum Status { PENDING, PARTIALLY_DISPENSED, DISPENSED, REJECTED }

    private final String id;
    private final String patientId;
    private final String doctorId;
    private final String visitId;
    private final List<PrescriptionItem> items;
    private Status status;
    private String rejectionReason;
    private final LocalDate date;

    public Prescription(String id, String patientId, String doctorId,
                        List<PrescriptionItem> items, LocalDate date) {
        this(id, patientId, doctorId, items, date, null);
    }

    public Prescription(String id, String patientId, String doctorId,
                        List<PrescriptionItem> items, LocalDate date, String visitId) {
        this.id = requireText(id, "Prescription ID");
        this.patientId = requireText(patientId, "Patient ID");
        this.doctorId = requireText(doctorId, "Doctor ID");
        this.visitId = visitId == null ? null : requireText(visitId, "Visit ID");
        if (items == null || items.isEmpty())
            throw new IllegalArgumentException("A prescription must contain at least one item.");
        if (items.stream().anyMatch(item -> item == null))
            throw new IllegalArgumentException("Prescription items cannot contain null values.");
        this.items = new ArrayList<>(items);
        this.date = date == null ? LocalDate.now() : date;
        this.status = Status.PENDING;
    }

    private Prescription(Prescription original, String visitId) {
        this.id = original.id;
        this.patientId = original.patientId;
        this.doctorId = original.doctorId;
        this.visitId = visitId;
        this.items = new ArrayList<>(original.items);
        this.date = original.date;
        this.status = original.status;
        this.rejectionReason = original.rejectionReason;
    }

    public Prescription copy() {
        return new Prescription(this, visitId);
    }

    public static Prescription restore(String id, String patientId, String doctorId,
                                       List<PrescriptionItem> items, LocalDate date,
                                       String visitId, Status status, String rejectionReason) {
        Prescription prescription = new Prescription(id, patientId, doctorId, items, date, visitId);
        prescription.status = status;
        prescription.rejectionReason = rejectionReason;
        return prescription;
    }

    /** Links a prescription created before visit IDs were stored. */
    public Prescription withVisitId(String visitId) {
        String id = requireText(visitId, "Visit ID");
        if (this.visitId != null && !this.visitId.equals(id))
            throw new IllegalArgumentException("This prescription is already linked to another visit.");
        return new Prescription(this, id);
    }

    @Override
    public String getId() { return id; }
    public String getPatientId() { return patientId; }
    public String getDoctorId() { return doctorId; }
    public String getVisitId() { return visitId; }
    public List<PrescriptionItem> getItems() { return List.copyOf(items); }
    public Status getStatus() { return status; }
    public String getRejectionReason() { return rejectionReason; }
    public LocalDate getDate() { return date; }

    public void reject(String reason) {
        String validatedReason = requireText(reason, "Rejection reason");
        updateStatus(Status.REJECTED);
        rejectionReason = validatedReason;
    }

    /** Records dispensing for one prescription line, using its zero-based index. */
    public void recordDispensed(int itemIndex, int quantity) {
        if (status == Status.REJECTED || status == Status.DISPENSED)
            throw new IllegalArgumentException("This prescription is already closed.");
        if (itemIndex < 0 || itemIndex >= items.size())
            throw new IllegalArgumentException("Prescription item does not exist.");

        PrescriptionItem updated = items.get(itemIndex).withAdditionalDispensed(quantity);
        items.set(itemIndex, updated);
        status = items.stream().allMatch(item -> item.remaining() == 0)
                ? Status.DISPENSED : Status.PARTIALLY_DISPENSED;
    }

    /** Updates status while enforcing the allowed prescription workflow. */
    public void updateStatus(Status newStatus) {
        if (newStatus == null) throw new IllegalArgumentException("Prescription status is required.");
        if (status == Status.REJECTED || status == Status.DISPENSED)
            throw new IllegalArgumentException("This prescription is already closed.");

        boolean anyDispensed = items.stream().anyMatch(item -> item.getDispensed() > 0);
        boolean allDispensed = items.stream().allMatch(item -> item.remaining() == 0);

        switch (newStatus) {
            case REJECTED:
                if (anyDispensed) throw new IllegalArgumentException("A prescription cannot be rejected after dispensing has started.");
                break;
            case PARTIALLY_DISPENSED:
                if (!anyDispensed || allDispensed)
                    throw new IllegalArgumentException("Prescription must be partly, but not fully, dispensed.");
                break;
            case DISPENSED:
                if (!allDispensed)
                    throw new IllegalArgumentException("All prescription items must be dispensed first.");
                break;
            case PENDING:
                if (anyDispensed) throw new IllegalArgumentException("A partially dispensed prescription cannot return to pending.");
                break;
            default:
                throw new IllegalArgumentException("Unsupported prescription status.");
        }
        status = newStatus;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.trim().isEmpty())
            throw new IllegalArgumentException(field + " is required.");
        return value.trim();
    }
}
