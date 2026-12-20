package model;

import java.io.Serializable;

public class Consultation implements Identifiable, Serializable {
    private static final long serialVersionUID = 1L;
    private String id;
    private String patientId;
    private String doctorId;
    private String appointmentId;
    private String date;
    private String symptoms;
    private String vitals;
    private String diagnosis;
    private String notes;
    private String tests;

    public Consultation(String id, String patientId, String doctorId, String appointmentId, String date,
            String symptoms, String vitals, String diagnosis, String notes, String tests) {
        this.id = id;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.appointmentId = appointmentId;
        this.date = date;
        this.symptoms = symptoms;
        this.vitals = vitals;
        this.diagnosis = diagnosis;
        this.notes = notes;
        this.tests = tests;
    }

    @Override
    public String getId() {
        return id;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    public String getDate() {
        return date;
    }

    public String getSymptoms() {
        return symptoms;
    }

    public String getVitals() {
        return vitals;
    }

    public String getDiagnosis() {
        return diagnosis;
    }

    public String getNotes() {
        return notes;
    }

    public String getTests() {
        return tests;
    }

}