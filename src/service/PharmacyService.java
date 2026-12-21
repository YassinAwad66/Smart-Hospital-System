package service;

import data.Repository;
import exceptions.HospitalException;
import model.Invoice;
import model.InvoiceItem;
import model.Medication;
import model.Prescription;
import model.PrescriptionItem;
import validation.Validator;

import java.math.BigDecimal;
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

    /** Original entry point for consultation callers with prevalidated prescriptions. */
    public void submit(Prescription prescription) {
        String error = trySubmit(prescription);
        if (error != null) throw new IllegalArgumentException(error);
    }

    public String trySubmit(Prescription prescription) {
        if (prescription == null) return "A prescription is required.";
        String error = Validator.required(prescription.getVisitId(), "Visit ID");
        if (error != null) return error;
        if (prescription.getStatus() != Prescription.Status.PENDING) {
            return "Only pending prescriptions can be submitted.";
        }
        if (prescriptions.findById(prescription.getId()) != null) {
            return "A prescription with this ID already exists.";
        }
        for (PrescriptionItem item : prescription.getItems()) {
            if (medications.findById(item.getMedicationId()) == null) {
                return "Medication not found: " + item.getMedicationId();
            }
        }
        prescriptions.save(prescription.copy());
        return null;
    }

    public String linkToVisit(String prescriptionId, String visitId) {
        String error = Validator.required(visitId, "Visit ID");
        if (error != null) return error;
        Prescription prescription = findPrescription(prescriptionId);
        error = prescriptionError(prescriptionId, prescription);
        if (error != null) return error;
        if (prescription.getVisitId() != null && !prescription.getVisitId().equals(visitId.strip())) {
            return "This prescription is already linked to another visit.";
        }
        Prescription linked = prescription.withVisitId(visitId);
        error = visitInvoiceError(linked, billing.findById(linked.getVisitId()));
        if (error != null) return error;
        prescriptions.save(linked);
        return null;
    }

    public List<Prescription> pending() {
        return prescriptions.findAll().stream()
                .filter(prescription -> prescription.getStatus() == Prescription.Status.PENDING
                        || prescription.getStatus() == Prescription.Status.PARTIALLY_DISPENSED)
                .map(Prescription::copy)
                .toList();
    }

    public List<Prescription> getPrescriptions() {
        return prescriptions.findAll();
    }

    public List<Medication> inventory() {
        return medications.findAll().stream().map(PharmacyService::copyMedication).toList();
    }

    public List<Medication> lowStock() {
        return medications.findAll().stream().filter(Medication::isLowStock)
                .map(PharmacyService::copyMedication).toList();
    }

    public String addMedication(String id, String name, String category,
                                                       int stock, int reorderLevel, BigDecimal price) {
        String error = Validator.firstError(Validator.required(id, "Medication ID"),
                Validator.required(name, "Medication name"), Validator.required(category, "Category"),
                Validator.notNegative(stock, "Opening stock"), Validator.notNegative(reorderLevel, "Reorder level"),
                InvoiceItem.priceError(price, "Unit price"));
        if (error != null) return error;
        return addMedication(new Medication(id, name, category, stock, reorderLevel, price));
    }

    public String addMedication(Medication medication) {
        if (medication == null) return "Medication is required.";
        if (medications.findById(medication.getId()) != null) {
            return "A medication with this ID already exists.";
        }
        medications.save(copyMedication(medication));
        return null;
    }

    public String addStock(String medicationId, int quantity) {
        String error = Validator.firstError(Validator.required(medicationId, "Medication ID"),
                Validator.positive(quantity, "Added stock quantity"));
        if (error != null) return error;
        Medication original = medications.findById(medicationId.strip());
        if (original == null) return "Medication not found: " + medicationId;
        if (quantity > Integer.MAX_VALUE - original.getStock()) {
            return "Stock exceeds the supported quantity.";
        }

        Medication updated = copyMedication(original);
        updated.addStock(quantity);
        medications.save(updated);
        return null;
    }

    public String reject(String prescriptionId, String reason) {
        String error = Validator.required(reason, "Rejection reason");
        if (error != null) return error;
        Prescription original = findPrescription(prescriptionId);
        error = prescriptionError(prescriptionId, original);
        if (error != null) return error;
        Prescription prescription = original.copy();
        if (prescription.getStatus() != Prescription.Status.PENDING) {
            return "Only a pending prescription can be rejected.";
        }
        prescription.reject(reason);
        prescriptions.save(prescription);
        return null;
    }

    /** Keys are zero-based prescription line indexes, values are quantities to dispense. */
    public String dispense(String prescriptionId, Map<Integer, Integer> quantities) {
        if (quantities == null || quantities.isEmpty()) {
            return "Enter a quantity for at least one prescription line.";
        }

        // Use the same lock as payment and discount updates until the dispensing save or rollback ends.
        synchronized (billing) {
            return dispenseAndCharge(prescriptionId, quantities);
        }
    }

    private String dispenseAndCharge(String prescriptionId, Map<Integer, Integer> quantities) {
        Prescription original = findPrescription(prescriptionId);
        String error = prescriptionError(prescriptionId, original);
        if (error != null) return error;
        if (original.getStatus() != Prescription.Status.PENDING
                && original.getStatus() != Prescription.Status.PARTIALLY_DISPENSED) {
            return "This prescription is already closed.";
        }
        Invoice invoice = billing.findById(original.getVisitId());
        error = visitInvoiceError(original, invoice);
        if (error != null) return error;

        Prescription updated = original.copy();
        List<PrescriptionItem> lines = original.getItems();
        Map<String, StockChange> stockChanges = new LinkedHashMap<>();
        List<InvoiceItem> charges = new ArrayList<>();
        for (Map.Entry<Integer, Integer> entry : quantities.entrySet()) {
            Integer index = entry.getKey();
            Integer quantity = entry.getValue();
            if (index == null || index < 0 || index >= lines.size() || quantity == null) {
                return "Select a valid prescription line and enter a quantity.";
            }
            error = Validator.positive(quantity, "Dispensing quantity");
            if (error != null) return error;
            PrescriptionItem line = lines.get(index);
            if (quantity > line.remaining()) {
                return "Quantity exceeds the prescription remainder.";
            }

            String medicationId = line.getMedicationId();
            StockChange change = stockChanges.get(medicationId);
            if (change == null) {
                Medication medication = medications.findById(medicationId);
                if (medication == null) return "Medication not found: " + medicationId;
                change = new StockChange(medication, copyMedication(medication));
                stockChanges.put(medicationId, change);
            }
            Medication medication = change.updated();
            if (quantity > medication.getStock()) {
                return "Insufficient stock for " + medication.getName() + ".";
            }
            medication.removeStock(quantity);
            updated.recordDispensed(index, quantity);
            charges.add(new InvoiceItem(medication.getName(), quantity, medication.getPrice()));
        }

        error = billing.prepareItems(invoice, charges);
        if (error != null) return error;
        saveDispensing(original, updated, stockChanges, invoice);
        return null;
    }

    private void saveDispensing(Prescription original, Prescription updated,
                                Map<String, StockChange> stockChanges, Invoice invoice) {
        Deque<Runnable> undo = new ArrayDeque<>();
        try {
            for (StockChange change : stockChanges.values()) {
                medications.save(change.updated());
                undo.push(() -> medications.save(change.original()));
            }
            prescriptions.save(updated);
            undo.push(() -> prescriptions.save(original));
            billing.saveDispensingCharges(invoice);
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
                throw new HospitalException("Dispensing failed and some records could not be restored. Check the records before retrying.", failure);
            }
            throw new HospitalException("Dispensing could not be saved. Previous records were restored.", failure);
        }
    }

    private String visitInvoiceError(Prescription prescription, Invoice invoice) {
        String error = Validator.required(prescription.getVisitId(), "Visit ID");
        if (error != null) return "Link this prescription to its visit before dispensing.";
        if (invoice == null || !invoice.getPatientId().equals(prescription.getPatientId())) {
            return "The visit invoice could not be found for this patient.";
        }
        return invoice.isCancelled() ? "The invoice for this visit has been cancelled." : null;
    }

    public Prescription findPrescription(String id) {
        if (Validator.required(id, "Prescription ID") != null) return null;
        Prescription prescription = prescriptions.findById(id.strip());
        return prescription == null ? null : prescription.copy();
    }

    private String prescriptionError(String id, Prescription prescription) {
        String error = Validator.required(id, "Prescription ID");
        if (error != null) return error;
        return prescription == null ? "Prescription not found: " + id : null;
    }

    void rollbackSubmittedPrescription(String id) {
        Prescription prescription = prescriptions.findById(id);
        if (prescription == null) return;
        if (prescription.getStatus() != Prescription.Status.PENDING
                || prescription.getItems().stream().anyMatch(item -> item.getDispensed() > 0)) {
            throw new HospitalException("Cannot roll back a prescription that is no longer pending.");
        }
        prescriptions.delete(id);
    }

    private static Medication copyMedication(Medication medication) {
        return new Medication(medication.getId(), medication.getName(), medication.getCategory(),
                medication.getStock(), medication.getReorderLevel(), medication.getPrice());
    }

    private record StockChange(Medication original, Medication updated) {}
}
