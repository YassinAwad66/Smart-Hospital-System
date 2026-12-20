package model;

import java.io.Serializable;
import java.time.LocalDateTime;
public class QueueEntry implements Identifiable, Serializable {
    private static final long serialVersionUID = 1L;
    public enum Priority {
        URGENT,
        HIGH,
        NORMAL
    }
    
    public enum Status {
        WAITING,
        IN_PROGRESS,
        COMPLETED,
        CALLED,
        NO_SHOW
    }
    private String id;
    private String token;
    private String appointmentId;
    private Priority priority;
    private Status status; 
    private LocalDateTime checkInTime;
    private LocalDateTime queueOrderTime;
    private int missedCalls;

    public QueueEntry(String id, String token, String appointmentId, Priority priority,LocalDateTime checkInTime) {
        this.id = id;
        this.token = token;
        this.appointmentId = appointmentId;
        this.priority =priority ;
        this.status = Status.WAITING;
        this.checkInTime = checkInTime;
        this.queueOrderTime = checkInTime;
        this.missedCalls = 0;
    }
    public long getWaitingTimeInMinutes() {
        if (status == Status.WAITING) {
            LocalDateTime now = LocalDateTime.now();
            return java.time.Duration.between(checkInTime, now).toMinutes();
        }
        return 0L;
    }
    @Override
    public String getId() {
        return id;
    }

    public String getToken() {
        return token;
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    public Priority getPriority() {
        return priority;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public int getMissedCalls() {
        return missedCalls;
    }

    public LocalDateTime getCheckInTime() {
    return checkInTime;
    }

    public LocalDateTime getQueueOrderTime() {
    return queueOrderTime;
    }

    public void setQueueOrderTime(LocalDateTime queueOrderTime) {
        this.queueOrderTime = queueOrderTime;
    }
    
    public void incrementMissedCalls() {
        missedCalls++;
    }
    public void setPriority(Priority priority) {
    this.priority = priority;
}
}
