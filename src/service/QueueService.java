package service;

import validation.Validator;
import model.QueueEntry;
import data.Repository;
import model.Appointment;
import model.AppointmentStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public class QueueService {

    private Repository<QueueEntry> queueRepository;
    private List<DataListener> listeners = new ArrayList<>();
    private Repository<Appointment> appointmentRepository;

    public QueueService(
            Repository<QueueEntry> queueRepository,
            Repository<Appointment> appointmentRepository) {

        this.queueRepository = queueRepository;
        this.appointmentRepository = appointmentRepository;
    }

    public void addListener(DataListener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void removeListener(DataListener listener) {
        listeners.remove(listener);
    }

    private void notifyListeners() {
        for (DataListener listener : listeners) {
            listener.onDataChanged();
        }
    }

    public QueueEntry checkIn(String appointmentId, QueueEntry.Priority priority) {

        String error = Validator.firstError(
                Validator.required(appointmentId, "Appointment ID"),
                priority == null ? "Priority is required." : null);

        if (error != null) {
            return null;
        }

        Appointment appointment = appointmentRepository.findById(appointmentId);

        if (appointment == null) {
            return null;
        }

        if (appointment.getStatus() != AppointmentStatus.BOOKED) {
            return null;
        }

        if (appointment.getStartTime() == null ||
                !appointment.getStartTime().toLocalDate().equals(LocalDate.now())) {
            return null;
        }

        for (QueueEntry existingEntry : queueRepository.findAll()) {
            if (existingEntry.getAppointmentId().equals(appointmentId)) {
                return null;
            }
        }

        String id = IdGenerator.next("Q", queueRepository.findAll());
        String token = generateToken();

        QueueEntry entry = new QueueEntry(
                id,
                token,
                appointmentId,
                priority,
                LocalDateTime.now());

        appointment.changeStatus(AppointmentStatus.CHECKED_IN);

        appointmentRepository.save(appointment);
        queueRepository.save(entry);

        notifyListeners();

        return entry;
    }

    private String generateToken() {

        List<QueueEntry> entries = queueRepository.findAll();
        Set<String> existingTokens = new HashSet<>();

        LocalDate today = LocalDate.now();

        for (QueueEntry entry : entries) {
            if (entry.getCheckInTime().toLocalDate().equals(today)) {
                existingTokens.add(entry.getToken());
            }
        }

        int number = 1;
        String token = "Q" + String.format("%03d", number);

        while (existingTokens.contains(token)) {
            number++;
            token = "Q" + String.format("%03d", number);
        }

        return token;
    }

    public QueueEntry callNext(String doctorId) {

        if (doctorId == null || doctorId.isBlank()) {
            return null;
        }

        QueueEntry nextPatient = null;

        for (QueueEntry entry : queueRepository.findAll()) {

            if (entry.getStatus() != QueueEntry.Status.WAITING) {
                continue;
            }

            if (!entry.getCheckInTime().toLocalDate()
                    .equals(LocalDate.now())) {
                continue;
            }

            Appointment appointment = appointmentRepository
                    .findById(entry.getAppointmentId());

            if (appointment == null
                    || appointment.getStatus() != AppointmentStatus.CHECKED_IN
                    || !doctorId.equals(appointment.getDoctorId())) {
                continue;
            }

            if (nextPatient == null
                    || entry.getPriority()
                            .compareTo(nextPatient.getPriority()) < 0
                    || (entry.getPriority() == nextPatient.getPriority()
                            && entry.getQueueOrderTime().isBefore(
                                    nextPatient.getQueueOrderTime()))) {

                nextPatient = entry;
            }
        }

        if (nextPatient != null) {
            nextPatient.setStatus(QueueEntry.Status.CALLED);
            queueRepository.save(nextPatient);
            notifyListeners();
        }

        return nextPatient;
    }

    public void noResponse(String entryId) {

        QueueEntry entry = queueRepository.findById(entryId);

        if (entry == null) {
            return;
        }

        if (entry.getStatus() != QueueEntry.Status.CALLED) {
            return;
        }

        entry.incrementMissedCalls();

        if (entry.getMissedCalls() >= 2) {
            Appointment appointment = appointmentRepository.findById(entry.getAppointmentId());
            if (appointment == null || appointment.getStatus() != AppointmentStatus.CHECKED_IN) {
                throw new IllegalStateException("The checked-in appointment could not be found.");
            }
            appointment.changeStatus(AppointmentStatus.NO_SHOW);
            appointmentRepository.save(appointment);
            entry.setStatus(QueueEntry.Status.NO_SHOW);
        } else {
            entry.setStatus(QueueEntry.Status.WAITING);
            entry.setQueueOrderTime(LocalDateTime.now());
        }

        queueRepository.save(entry);
        notifyListeners();
    }

    public QueueEntry startConsultation(String entryId) {

        QueueEntry entry = queueRepository.findById(entryId);

        if (entry == null ||
                entry.getStatus() != QueueEntry.Status.CALLED) {
            return null;
        }

        Appointment appointment = appointmentRepository.findById(entry.getAppointmentId());
        if (appointment == null || appointment.getStatus() != AppointmentStatus.IN_PROGRESS) {
            return null;
        }

        entry.setStatus(QueueEntry.Status.IN_PROGRESS);

        queueRepository.save(entry);
        notifyListeners();

        return entry;
    }

    public QueueEntry completeQueueEntry(String entryId) {

        QueueEntry entry = queueRepository.findById(entryId);

        if (entry == null ||
                entry.getStatus() != QueueEntry.Status.IN_PROGRESS) {
            return null;
        }

        Appointment appointment = appointmentRepository.findById(entry.getAppointmentId());
        if (appointment == null || appointment.getStatus() != AppointmentStatus.COMPLETED) {
            return null;
        }

        entry.setStatus(QueueEntry.Status.COMPLETED);

        queueRepository.save(entry);
        notifyListeners();

        return entry;
    }

    public List<QueueEntry> getWaitingEntries() {

        List<QueueEntry> waitingEntries = new ArrayList<>();

        for (QueueEntry entry : queueRepository.findAll()) {
            if (entry.getStatus() == QueueEntry.Status.WAITING) {
                waitingEntries.add(entry);
            }
        }

        waitingEntries.sort(
                Comparator.comparing(QueueEntry::getPriority)
                        .thenComparing(QueueEntry::getQueueOrderTime));

        return waitingEntries;
    }

    public List<QueueEntry> getAllEntries() {
        return new ArrayList<>(queueRepository.findAll());
    }

    public int getCountByStatus(QueueEntry.Status status) {

        if (status == null) {
            return 0;
        }

        int count = 0;

        for (QueueEntry entry : queueRepository.findAll()) {
            if (entry.getStatus() == status) {
                count++;
            }
        }

        return count;
    }

    public boolean updatePriority(String entryId, QueueEntry.Priority priority) {

        if (priority == null) {
            return false;
        }

        QueueEntry entry = queueRepository.findById(entryId);

        if (entry == null ||
                entry.getStatus() != QueueEntry.Status.WAITING) {
            return false;
        }

        entry.setPriority(priority);

        queueRepository.save(entry);
        notifyListeners();

        return true;
    }
}
