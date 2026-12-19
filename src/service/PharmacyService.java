package service;

import data.Repository;
import exceptions.HospitalException;
import model.Invoice;
import model.InvoiceItem;
import model.Medication;
import model.Prescription;
import model.PrescriptionItem;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class PharmacyService {
    private final Repository<Medication> medications;
    private final Repository<Prescription> prescriptions;
    private final BillingService billing;

    public PharmacyService(Repository<Medication> medications, Repository<Prescription> prescriptions,
            BillingService billing) {
        this.medications = Objects.requireNonNull(medications);
        this.prescriptions = Objects.requireNonNull(prescriptions);
        this.billing = Objects.requireNonNull(billing);
    }

    public void submit(Prescription prescription) {
        if (prescription == null || prescription.getVisitId() == null) {
            throw new HospitalException("A prescription with a visit ID is required.");
        }
        if (prescription.getStatus() != Prescription.Status.PENDING) {
            throw new HospitalException("Only pending prescriptions can be submitted.");
        }
        if (prescriptions.findById(prescription.getId()) != null) {
            throw new HospitalException("A prescription with this ID already exists.");
        }
        for (PrescriptionItem item : prescription.getItems()) {
            requireMedication(item.getMedicationId());
        }
        prescriptions.save(prescription.copy());
    }

    public Prescription linkToVisit(String prescriptionId, String visitId) {
        Prescription linked = requirePrescription(prescriptionId).withVisitId(visitId);
        requireVisitInvoice(linked);
        prescriptions.save(linked);
        return linked.copy();
    }

    public List<Prescription> pending() {
        return prescriptions.findAll().stream()
                .filter(prescription -> prescription.getStatus() == Prescription.Status.PENDING
                        || prescription.getStatus() == Prescription.Status.PARTIALLY_DISPENSED)
                .map(Prescription::copy)
                .toList();
    }

    public List<Medication> inventory() {
        return medications.findAll().stream().map(PharmacyService::copyMedication).toList();
    }

    public List<Medication> lowStock() {
        return medications.findAll().stream().filter(Medication::isLowStock)
                .map(PharmacyService::copyMedication).toList();
    }

    public void addMedication(Medication medication) {
        if (medication == null) {
            throw new HospitalException("Medication is required.");
        }
        if (medications.findById(medication.getId()) != null) {
            throw new HospitalException("A medication with this ID already exists.");
        }
        medications.save(copyMedication(medication));
    }

    public Medication addStock(String medicationId, int quantity) {
        Medication medication = copyMedication(requireMedication(medicationId));
        try {
            medication.addStock(quantity);
        } catch (ArithmeticException e) {
            throw new HospitalException("Stock exceeds the supported quantity.", e);
        }
        medications.save(medication);
        return copyMedication(medication);
    }

    public Prescription reject(String prescriptionId, String reason) {
        Prescription prescription = requirePrescription(prescriptionId).copy();
        prescription.reject(reason);
        prescriptions.save(prescription);
        return prescription.copy();
    }

    /**
     * Keys are zero-based prescription line indexes, values are quantities to
     * dispense.
     */
    public Prescription dispense(String prescriptionId, Map<Integer, Integer> quantities) {
        if (quantities == null || quantities.isEmpty()) {
            throw new HospitalException("Enter a quantity for at least one prescription line.");
        }

        Prescription original = requirePrescription(prescriptionId);
        Prescription updated = original.copy();
        String invoiceId = requireVisitInvoice(updated).getId();
        List<PrescriptionItem> lines = original.getItems();
        Map<String, StockChange> stockChanges = new LinkedHashMap<>();
        List<InvoiceItem> charges = new ArrayList<>();

        for (Map.Entry<Integer, Integer> entry : quantities.entrySet()) {
            Integer index = entry.getKey();
            Integer quantity = entry.getValue();
            if (index == null || quantity == null) {
                throw new HospitalException("Select a prescription line and enter a quantity.");
            }
            updated.recordDispensed(index, quantity);

            String medicationId = lines.get(index).getMedicationId();
            StockChange change = stockChanges.computeIfAbsent(medicationId, id -> {
                Medication medication = requireMedication(id);
                return new StockChange(medication, copyMedication(medication));
            });
            Medication medication = change.updated();
            medication.removeStock(quantity);
            charges.add(new InvoiceItem(medication.getName(), quantity, medication.getPrice()));
        }

        saveDispensing(invoiceId, original, updated, stockChanges, charges);
        return updated.copy();
    }

    private void saveDispensing(String invoiceId, Prescription original, Prescription updated,
            Map<String, StockChange> stockChanges, List<InvoiceItem> charges) {
        Deque<Runnable> undo = new ArrayDeque<>();
        try {
            for (StockChange change : stockChanges.values()) {
                medications.save(change.updated());
                undo.push(() -> medications.save(change.original()));
            }
            prescriptions.save(updated);
            undo.push(() -> prescriptions.save(original));
            billing.addDispensingCharges(invoiceId, charges);
        } catch (RuntimeException failure) {
            boolean rollbackFailed = false;
            while (!undo.isEmpty()) {
                try {
                    undo.pop().run();
                } catch (RuntimeException rollbackError) {
                    failure.addSuppressed(rollbackError);
                    rollbackFailed = true;
                }
            }
            if (rollbackFailed) {
                throw new HospitalException(
                        "Dispensing failed and some records could not be restored. Check the records before retrying.",
                        failure);
            }
            throw new HospitalException("Dispensing could not be saved. Previous records were restored.", failure);
        }
    }

    private Invoice requireVisitInvoice(Prescription prescription) {
        if (prescription.getVisitId() == null) {
            throw new HospitalException("Link this prescription to its visit before dispensing.");
        }
        Invoice invoice = billing.findById(prescription.getVisitId());
        if (invoice == null || !invoice.getPatientId().equals(prescription.getPatientId())) {
            throw new HospitalException("The visit invoice could not be found for this patient.");
        }
        if (invoice.isCancelled()) {
            throw new HospitalException("The invoice for this visit has been cancelled.");
        }
        return invoice;
    }

    private Prescription requirePrescription(String id) {
        Prescription prescription = prescriptions.findById(id);
        if (prescription == null) {
            throw new HospitalException("Prescription not found: " + id);
        }
        return prescription;
    }

    private Medication requireMedication(String id) {
        Medication medication = medications.findById(id);
        if (medication == null) {
            throw new HospitalException("Medication not found: " + id);
        }
        return medication;
    }

    private static Medication copyMedication(Medication medication) {
        return new Medication(medication.getId(), medication.getName(), medication.getCategory(),
                medication.getStock(), medication.getReorderLevel(), medication.getPrice());
    }

    private record StockChange(Medication original, Medication updated) {
    }

    // added
    void rollbackSubmittedPrescription(String prescriptionId) {

        // Find the prescription that was submitted.
        Prescription prescription = prescriptions.findById(prescriptionId);

        // Nothing to undo if it doesn't exist.
        if (prescription == null) {
            return;
        }

        // Check whether any medication has already been dispensed.
        boolean hasDispensedItems = prescription.getItems().stream()
                .anyMatch(item -> item.getDispensed() > 0);

        // Only remove a prescription that is still pending.
        if (prescription.getStatus() != Prescription.Status.PENDING
                || hasDispensedItems) {
            throw new HospitalException(
                    "Cannot remove a prescription that is no longer pending.");
        }

        // Remove the prescription after a failed visit completion.
        prescriptions.delete(prescriptionId);
    }
}
