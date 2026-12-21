package service;

import model.Appointment;
import model.AppointmentStatus;
import model.Consultation;
import model.InvoiceItem;
import model.Prescription;

import java.math.BigDecimal;
import java.util.*;
import data.Repository;
import exceptions.HospitalException;

public class ConsultationService {
    private Repository<Consultation> consultationRepository;
    private AppointmentService appointmentService;
    private final PatientService patientService;
    private PharmacyService pharmacyService;
    private BillingService billingService;

    public ConsultationService(
            Repository<Consultation> consultationRepository,
            AppointmentService appointmentService,
            PharmacyService pharmacyService,
            BillingService billingService,
            PatientService patientService) {

        this.consultationRepository = Objects.requireNonNull(consultationRepository);
        this.appointmentService = Objects.requireNonNull(appointmentService);
        this.pharmacyService = Objects.requireNonNull(pharmacyService);
        this.billingService = Objects.requireNonNull(billingService);
        this.patientService = Objects.requireNonNull(patientService);
    }

    public void start(String appointmentId) {
        // check the existance of appointment id and it state and assigned it to be
        // in-progress
        appointmentService.startVisit(appointmentId);
    }

    public List<Consultation> history(String patientId) {
        // check patient-id
        if (patientId == null || patientId.isBlank()) {
            throw new HospitalException("Patient ID is required.");
        }
        // check the existance of patient
        if (patientService.findById(patientId) == null) {
            throw new HospitalException("Patient not found: " + patientId);
        }
        // to add all consultation history of patient
        List<Consultation> result = new ArrayList<>();

        for (Consultation consultation : consultationRepository.findAll()) {
            if (patientId.equals(consultation.getPatientId())) {
                result.add(consultation);
            }
        }

        return List.copyOf(result);
    }

    public String nextConsultationId() {
        return IdGenerator.next("C", consultationRepository.findAll());
    }

    public String nextPrescriptionId() {
        return IdGenerator.next("RX", pharmacyService.getPrescriptions());
    }

    private Appointment validateVisit(Consultation consultation) {
        if (consultation == null) {
            throw new HospitalException("Consultation is required.");
        }
        // check consultation id
        if (consultation.getId() == null || consultation.getId().isBlank()) {
            throw new HospitalException("Consultation ID is required.");
        }
        if (consultationRepository.findById(consultation.getId()) != null) {
            throw new HospitalException("A consultation with this ID already exists.");
        }
        // check consultation-diagnosis
        if (consultation.getDiagnosis() == null
                || consultation.getDiagnosis().isBlank()) {
            throw new HospitalException("Diagnosis is required to complete the visit.");
        }
        // check if the patient correctly occur in the patient-service
        if (patientService.findById(consultation.getPatientId()) == null) {
            throw new HospitalException(
                    "Patient not found: " + consultation.getPatientId());
        }

        Appointment appointment = appointmentService.getAppointment(consultation.getAppointmentId());

        if (appointment.getStatus() != AppointmentStatus.IN_PROGRESS) {
            throw new HospitalException(
                    "The appointment must be in progress before completing the visit.");
        }

        if (!appointment.getPatientId().equals(consultation.getPatientId())
                || !appointment.getDoctorId().equals(consultation.getDoctorId())) {
            throw new HospitalException(
                    "Consultation details do not match the appointment.");
        }
        // to check if the consultation if already exist
        for (Consultation saved : consultationRepository.findAll()) {
            if (saved.getAppointmentId().equals(consultation.getAppointmentId())) {
                throw new HospitalException(
                        "A consultation already exists for this appointment.");
            }
        }

        return appointment;
    }

    /**
     * Facade entry point for completing a visit across the hospital services.
     * Validates the request and coordinates saving the visit and its related records.
     */
    public Consultation completeVisit(
            Consultation consultation,
            Prescription prescription,
            BigDecimal consultationFee,
            List<InvoiceItem> testCharges) {

        validateVisit(consultation);
        validateCharges(consultationFee, testCharges);
        Prescription linkedPrescription =
                preparePrescription(consultation, prescription);
        return saveCompletedVisit(
                consultation, linkedPrescription, consultationFee, testCharges);
    }

    private void validateCharges(
            BigDecimal consultationFee, List<InvoiceItem> testCharges) {
        // A consultation fee must be zero or more.
        if (consultationFee == null || consultationFee.signum() < 0) {
            throw new HospitalException(
                    "Consultation fee cannot be null or negative.");
        }

        // Make sure the test charges list is present and has no empty items.
        if (testCharges == null || testCharges.stream().anyMatch(Objects::isNull)) {
            throw new HospitalException(
                    "Test charges must be provided and cannot contain null items.");
        }
    }

    private Consultation saveCompletedVisit(
            Consultation consultation,
            Prescription linkedPrescription,
            BigDecimal consultationFee,
            List<InvoiceItem> testCharges) {
        // Track what was saved so we can undo it if a later step fails.
        boolean consultationSaved = false;
        boolean prescriptionSubmitted = false;
        boolean invoiceCreated = false;

        try {
            // Save the consultation details.
            consultationRepository.save(consultation);
            consultationSaved = true;

            // Send the prescription to the pharmacy when there is one.
            if (linkedPrescription != null) {
                pharmacyService.submit(linkedPrescription);
                prescriptionSubmitted = true;
            }

            // Create the invoice for the visit and any requested tests.
            billingService.createInvoice(
                    consultation.getId(),
                    consultation.getPatientId(),
                    consultationFee,
                    testCharges);
            invoiceCreated = true;

            // Mark the appointment complete after the other saves succeed.
            appointmentService.completeVisit(
                    consultation.getAppointmentId());

            // Return the saved consultation.
            return consultation;

        } catch (RuntimeException failure) {
            // Undo successful steps in reverse order.
            boolean rollbackFailed = false;

            // Remove the invoice if it was created.
            if (invoiceCreated) {
                rollbackFailed |= rollback(
                        () -> billingService.rollbackNewInvoice(
                                consultation.getId()),
                        failure);
            }

            // Remove the prescription if it was submitted.
            if (prescriptionSubmitted) {
                rollbackFailed |= rollback(
                        () -> pharmacyService.rollbackSubmittedPrescription(
                                linkedPrescription.getId()),
                        failure);
            }

            // Remove the consultation if it was saved.
            if (consultationSaved) {
                rollbackFailed |= rollback(
                        () -> consultationRepository.delete(
                                consultation.getId()),
                        failure);
            }

            // Let the caller know if any saved data could not be restored.
            if (rollbackFailed) {
                throw new HospitalException(
                        "Visit completion failed and some saved data could not be restored.",
                        failure);
            }

            // The visit failed, but the earlier saves were undone.
            throw new HospitalException(
                    "Visit completion failed. " + failure.getMessage(),
                    failure);
        }
    }

    private Prescription preparePrescription(
            Consultation consultation,
            Prescription prescription) {

        // A visit can be completed without a prescription.
        if (prescription == null) {
            return null;
        }

        // The prescription must belong to the same patient and doctor.
        if (!Objects.equals(prescription.getPatientId(), consultation.getPatientId())
                || !Objects.equals(prescription.getDoctorId(), consultation.getDoctorId())) {
            throw new HospitalException(
                    "Prescription details do not match the consultation.");
        }

        // Don't let a prescription that's linked elsewhere get reused here.
        if (prescription.getVisitId() != null
                && !prescription.getVisitId().equals(consultation.getId())) {
            throw new HospitalException(
                    "Prescription is linked to a different visit.");
        }

        // Add this visit ID if the prescription doesn't have one yet.
        if (prescription.getVisitId() == null) {
            return prescription.withVisitId(consultation.getId());
        }

        // It's already linked to this visit, so we can use it as is.
        return prescription;
    }

    private boolean rollback(Runnable action, RuntimeException failure) {
        try {
            // Try to undo one saved step.
            action.run();
            return false;
        } catch (RuntimeException rollbackError) {
            // Keep the rollback error so it isn't lost.
            failure.addSuppressed(rollbackError);
            return true;
        }

    }

}
