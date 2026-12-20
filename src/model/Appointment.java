package model;

import java.time.LocalDateTime;

public class Appointment implements Identifiable {
    private final String id;
    private String patientId;
    private String doctorId;
    private LocalDateTime startTime;
    private int duration; // in minutes
    private AppointmentStatus status;

    public Appointment(String id, String patientId, String doctorId, LocalDateTime startTime, int duration, AppointmentStatus status) {
        this.id = id;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.startTime = startTime;
        this.duration = duration;
        this.status = status;
    }

    // Getters and setters
    @Override 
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

    public LocalDateTime getStartTime() {
        return startTime;
    }
   public LocalDateTime getEndTime() {
    return startTime.plusMinutes(duration);
   }

    public void setStartTime(LocalDateTime startTime) {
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
