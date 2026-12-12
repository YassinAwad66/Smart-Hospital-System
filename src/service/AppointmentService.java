package service;

import model.*;
import data.Repository;

import java.time.*;
import java.util.*;

public class AppointmentService {

    private final Repository<Appointment> appointmentRepository;
    private final Repository<Patient> patientRepository;
    private final Repository<Doctor> doctorRepository;

    // Observer pattern
    private final List<DataListener> listeners = new ArrayList<>();

    public AppointmentService(
            Repository<Appointment> appointmentRepository,
            Repository<Patient> patientRepository,
            Repository<Doctor> doctorRepository) {

        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
    }

    // Register a listener
    public void addListener(DataListener listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    // Remove a listener
    public void removeListener(DataListener listener) {
        listeners.remove(listener);
    }

    // Notify all listeners after a successful change
    private void notifyListeners() {
        for (DataListener listener : listeners) {
            listener.onDataChanged();
        }
    }

    // Find available slots for a doctor on a selected date
    public List<LocalDateTime> freeSlots(
            String doctorId, LocalDate date) {

        Doctor doctor = getActiveDoctor(doctorId);

        if (!doctor.worksOn(date.getDayOfWeek())) {
            return new ArrayList<>();
        }

        List<LocalDateTime> slots = new ArrayList<>();

        LocalTime time = doctor.getStartTime();

        while (!time.plusMinutes(doctor.getSlotMinutes())
                    .isAfter(doctor.getEndTime())) {

            LocalDateTime slot =
                    LocalDateTime.of(date, time);

            if (slot.isAfter(LocalDateTime.now())
                    && !hasConflict(
                        doctorId,
                        slot,
                        doctor.getSlotMinutes(),
                        null)) {

                slots.add(slot);
            }

            time = time.plusMinutes(doctor.getSlotMinutes());
        }

        return slots;
    }

    // Book a new appointment
    public Appointment book(
            String patientId,
            String doctorId,
            LocalDateTime startTime) {

        Patient patient = patientRepository.findById(patientId);

        if (patient == null) {
            throw new IllegalArgumentException(
                "Patient does not exist");
        }

        Doctor doctor = getActiveDoctor(doctorId);

        validateSlot(doctor, startTime, null);

        Appointment appointment = new Appointment(
            UUID.randomUUID().toString(),
            patientId,
            doctorId,
            startTime,
            doctor.getSlotMinutes(),
            AppointmentStatus.BOOKED
        );

        appointmentRepository.save(appointment);

        notifyListeners();

        return appointment;
    }

    // Reschedule an existing appointment
    public void reschedule(
            String appointmentId,
            LocalDateTime newStartTime) {

        Appointment appointment =
                getAppointment(appointmentId);

        if (appointment.getStatus() != AppointmentStatus.BOOKED) {
            throw new IllegalStateException(
                "Only booked appointments can be rescheduled");
        }

        Doctor doctor = getActiveDoctor(
                appointment.getDoctorId());

        validateSlot(doctor, newStartTime, appointmentId);

        appointment.setStartTime(newStartTime);

        appointmentRepository.save(appointment);

        notifyListeners();
    }

    // Cancel an appointment
    public void cancel(String appointmentId) {

        Appointment appointment =
                getAppointment(appointmentId);

        appointment.changeStatus(
                AppointmentStatus.CANCELLED);

        appointmentRepository.save(appointment);

        notifyListeners();
    }

    // Check in a patient
    public void checkIn(String appointmentId) {

        Appointment appointment =
                getAppointment(appointmentId);

        appointment.changeStatus(
                AppointmentStatus.CHECKED_IN);

        appointmentRepository.save(appointment);

        notifyListeners();
    }

    // Get an existing appointment
    private Appointment getAppointment(String id) {

        Appointment appointment =
                appointmentRepository.findById(id);

        if (appointment == null) {
            throw new IllegalArgumentException(
                "Appointment not found");
        }

        return appointment;
    }

    // Get a doctor and make sure the doctor is active
    private Doctor getActiveDoctor(String doctorId) {

        Doctor doctor = doctorRepository.findById(doctorId);

        if (doctor == null) {
            throw new IllegalArgumentException(
                "Doctor does not exist");
        }

        if (!doctor.isActive()) {
            throw new IllegalStateException(
                "Doctor is inactive");
        }

        return doctor;
    }

    // Validate a selected appointment slot
    private void validateSlot(
            Doctor doctor,
            LocalDateTime startTime,
            String ignoredAppointmentId) {

        if (startTime == null ||
                !startTime.isAfter(LocalDateTime.now())) {

            throw new IllegalArgumentException(
                "Appointment must be in the future");
        }

        if (!doctor.worksOn(startTime.getDayOfWeek())) {
            throw new IllegalArgumentException(
                "Doctor does not work on this day");
        }

        LocalTime start = startTime.toLocalTime();

        LocalTime end = start.plusMinutes(
                doctor.getSlotMinutes());

        if (start.isBefore(doctor.getStartTime())
                || end.isAfter(doctor.getEndTime())) {

            throw new IllegalArgumentException(
                "Appointment is outside working hours");
        }

        if (hasConflict(
                doctor.getId(),
                startTime,
                doctor.getSlotMinutes(),
                ignoredAppointmentId)) {

            throw new IllegalStateException(
                "This appointment slot is already occupied");
        }
    }

    // Check whether another active appointment overlaps
    private boolean hasConflict(
            String doctorId,
            LocalDateTime newStart,
            int newDuration,
            String ignoredAppointmentId) {

        LocalDateTime newEnd = newStart.plusMinutes(newDuration);

        for (Appointment appointment : appointmentRepository.findAll()) {

            if (!appointment.getDoctorId().equals(doctorId)) {
                continue;
            }

            if (ignoredAppointmentId != null && appointment.getId().equals(ignoredAppointmentId)) {
                continue;
            }

            AppointmentStatus status = appointment.getStatus();

            if (status == AppointmentStatus.CANCELLED
                    || status == AppointmentStatus.NO_SHOW
                    || status == AppointmentStatus.COMPLETED) {
                continue;
            }

            LocalDateTime oldStart = appointment.getStartTime();

            LocalDateTime oldEnd = oldStart.plusMinutes(appointment.getDuration());

            // Two time intervals overlap
            if (newStart.isBefore(oldEnd)
                    && newEnd.isAfter(oldStart)) {
                return true;
            }
        }

        return false;
    }
}