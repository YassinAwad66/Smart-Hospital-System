package model;

public class Appointment {
    private final String id;
    private String patientId;
    private String doctorId;
    private String startTime;
    private int duration; // in minutes
    private AppointmentStatus status;

    public Appointment(String id, String patientId, String doctorId, String startTime, int duration, AppointmentStatus status) {
        this.id = id;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.startTime = startTime;
        this.duration = duration;
        this.status = status;
    }

    // Getters and setters
    public String getId() {
        return id;
    }

    public String getPatientId() {
        return patientId;
    }

    public void setPatientId(String patientId) {
        this.patientId = patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(String doctorId) {
        this.doctorId = doctorId;
    }

    public String getStartTime() {
        return startTime;
    }

    public void setStartTime(String startTime) {
        this.startTime = startTime;
    }

    public int getDuration() {
        return duration;
    }

    public void setDuration(int duration) {
        this.duration = duration;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public void changeStatus(AppointmentStatus status) {
        if (this.status.canMoveTo(status)) {
            this.status = status;
        } else {
            throw new IllegalArgumentException("Invalid status transition");
        }
    }
}
