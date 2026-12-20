package model;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import exceptions.HospitalException;
import validation.Validator;

public class Doctor extends Person {
    private static final long serialVersionUID = 1L;
    private final String departmentId;
    private final String specialty;
    private final Set<DayOfWeek> workingDays;
    private final LocalTime startTime, endTime;
    private final int slotMinutes;
    private final BigDecimal fee;
    private boolean active;

    public Doctor(String id, String name, String phone, String departmentId,
                  String specialty, Set<DayOfWeek> workingDays, LocalTime startTime,
                  LocalTime endTime, int slotMinutes, BigDecimal fee, boolean active) {
        super(id == null ? null : id.trim(), name == null ? null : name.trim(),
                phone == null ? null : phone.trim());
        String error = Validator.firstError(Validator.required(id, "Doctor ID"),
                Validator.name(name, "Doctor name"), Validator.phone(phone),
                Validator.required(departmentId, "Department"),
                Validator.required(specialty, "Specialty"),
                Validator.timeOrder(startTime, endTime),
                Validator.positive(slotMinutes, "Slot duration"),
                Validator.positive(fee, "Consultation fee"));
        if (error != null) throw new HospitalException(error);
        if (workingDays == null || workingDays.isEmpty() || workingDays.stream().anyMatch(Objects::isNull))
            throw new HospitalException("Select at least one working day.");
        if (slotMinutes > Duration.between(startTime, endTime).toMinutes())
            throw new HospitalException("Slot duration exceeds working hours.");
        this.departmentId = departmentId.trim();
        this.specialty = specialty.trim();
        this.workingDays = EnumSet.copyOf(workingDays);
        this.startTime = startTime;
        this.endTime = endTime;
        this.slotMinutes = slotMinutes;
        this.fee = fee;
        this.active = active;
    }
    public Doctor(Doctor other) {
        this(other.getId(), other.getName(), other.getPhone(), other.departmentId,
                other.specialty, other.workingDays, other.startTime, other.endTime,
                other.slotMinutes, other.fee, other.active);
    }
    public String getDepartmentId() { return departmentId; }
    public String getSpecialty() { return specialty; }
    public Set<DayOfWeek> getWorkingDays() { return Set.copyOf(workingDays); }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public int getSlotMinutes() { return slotMinutes; }
    public BigDecimal getFee() { return fee; }
    public BigDecimal getConsultationFee() { return fee; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public boolean worksOn(DayOfWeek day) { return active && workingDays.contains(day); }
    public boolean worksAt(LocalDateTime dateTime) {
        return dateTime != null && worksOn(dateTime.getDayOfWeek())
                && !dateTime.toLocalTime().isBefore(startTime)
                && !dateTime.plusMinutes(slotMinutes).isAfter(dateTime.toLocalDate().atTime(endTime));
    }
    @Override public String toString() { return getName(); }
}
