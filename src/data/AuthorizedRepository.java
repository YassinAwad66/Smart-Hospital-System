package data;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.io.*;
import java.util.function.Supplier;
import model.*;
import exceptions.HospitalException;

// Protection Proxy: delegates only authorized operations.
// Unauthorized operations throw HospitalException; out-of-scope reads are absent.
public class AuthorizedRepository<T extends Identifiable> implements Repository<T> {
    private final Repository<T> repository;
    private final Supplier<User> session;
    private final String type;
    private final Function<String, Appointment> appointments;
    private final Function<String, Consultation> consultations;

    public AuthorizedRepository(Repository<T> repository, Supplier<User> session,
                                String type, Function<String, Appointment> appointments,
                                Function<String, Consultation> consultations) {
        this.repository = repository;
        this.session = session;
        this.type = type;
        this.appointments = appointments;
        this.consultations = consultations;
    }

    private HospitalException denied(String operation) {
        return new HospitalException("You do not have permission to " + operation + " " + type + ".");
    }
    @Override public void save(T item) {
        User user = session.get();
        if (item == null || user == null || !user.isActive() || !user.getRole().canModify(type))
            throw denied("save");
        T before = repository.findById(item.getId());
        if (!canSave(user, type, before, item)) throw denied("save");
        repository.save(copy(item));
    }
    @Override public void delete(String id) {
        User user = session.get();
        if (user == null || !user.isActive() || !user.getRole().canModify(type)) throw denied("delete");
        T before = repository.findById(id);
        if (!canDelete(user, type, before)) throw denied("delete");
        repository.delete(id);
    }
    @Override public T findById(String id) {
        User user = session.get();
        if (!canRead(user, type, null)) throw denied("read");
        T record = repository.findById(id);
        return record != null && canRead(user, type, record) ? copy(record) : null;
    }
    @Override public List<T> findAll() {
        User user = session.get();
        if (!canRead(user, type, null)) throw denied("read");
        return repository.findAll().stream().filter(record -> canRead(user, type, record)).map(this::copy).toList();
    }

    // Protect against bypassing save() by changing a shared object.
    @SuppressWarnings("unchecked")
    private T copy(T record) {
        if (record == null) return null;

        // These team models currently do not implement Serializable.
        // Copy them using their existing public APIs, without editing them.
        if (record instanceof Appointment a) {
            return (T) new Appointment(a.getId(), a.getPatientId(), a.getDoctorId(),
                    a.getStartTime(), a.getDuration(), a.getStatus());
        }
        if (record instanceof QueueEntry q) {
            QueueEntry result = new QueueEntry(q.getId(), q.getToken(),
                    q.getAppointmentId(), q.getPriority(), q.getCheckInTime());
            result.setStatus(q.getStatus());
            result.setQueueOrderTime(q.getQueueOrderTime());
            for (int i = 0; i < q.getMissedCalls(); i++) result.incrementMissedCalls();
            return (T) result;
        }
        if (record instanceof Consultation c) {
            return (T) new Consultation(c.getId(), c.getPatientId(), c.getDoctorId(),
                    c.getAppointmentId(), c.getDate(), c.getSymptoms(), c.getVitals(),
                    c.getDiagnosis(), c.getNotes(), c.getTests());
        }

        // FileRepository already expects serializable records.
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
                out.writeObject(record);
            }
            try (ObjectInputStream in =
                    new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
                return (T) in.readObject();
            }
        } catch (IOException | ClassNotFoundException e) {
            throw new HospitalException("Cannot copy repository record.", e);
        }
    }

    // Role and operation rules.
    private boolean canRead(User user, String type, Identifiable record) {
        if (user == null || !user.isActive() || !user.getRole().canRead(type)) return false;
        if (user.getRole() != Role.DOCTOR || record == null) return true;
        if (record instanceof Appointment a) return owns(user, a.getDoctorId());
        if (record instanceof QueueEntry q) return ownsAppointment(user, q.getAppointmentId());
        if (record instanceof Prescription p) return owns(user, p.getDoctorId());
        if (record instanceof Invoice i) return ownsVisit(user, i.getId());
        // Consultation history includes prior visits by other doctors.
        return true;
    }

    private boolean canSave(User user, String type, Identifiable before, Identifiable after) {
        if (!mayWrite(user, type) || after == null || !after.getClass().getSimpleName().equals(type))
            return false;
        return switch (user.getRole()) {
            case ADMIN -> true;
            case RECEPTIONIST -> {
                if (after instanceof Appointment a) yield receptionistAppointment(before, a);
                if (after instanceof QueueEntry q) yield queueChange(before, q, false);
                yield after instanceof Patient;
            }
            case DOCTOR -> {
                if (after instanceof Appointment a) yield doctorAppointment(user, before, a);
                if (after instanceof QueueEntry q)
                    yield ownsAppointment(user, q.getAppointmentId()) && queueChange(before, q, true);
                if (after instanceof Consultation c)
                    yield before == null && owns(user, c.getDoctorId()) && validVisit(c);
                if (after instanceof Prescription p)
                    yield before == null && owns(user, p.getDoctorId())
                        && activeVisit(user, p.getVisitId(), p.getPatientId())
                        && p.getStatus() == Prescription.Status.PENDING;
                if (after instanceof Invoice i)
                    yield before == null && activeVisit(user, i.getId(), i.getPatientId())
                        && !i.isCancelled() && i.getPayments().isEmpty()
                        && i.getDiscountPolicy() instanceof DiscountPolicy.NoDiscount;
                yield false;
            }
            case PHARMACIST -> {
                if (after instanceof Medication) yield true;
                if (after instanceof Prescription p)
                    yield before instanceof Prescription old && samePrescription(old, p);
                if (after instanceof Invoice i)
                    yield before instanceof Invoice old && sameInvoiceBase(old, i)
                        && samePayments(old.getPayments(), i.getPayments())
                        && sameDiscount(old.getDiscountPolicy(), i.getDiscountPolicy())
                        && Objects.equals(old.getCancelledOn(), i.getCancelledOn())
                        && Objects.equals(old.getCancellationReason(), i.getCancellationReason())
                        && !old.isCancelled() && i.getItems().size() > old.getItems().size();
                yield false;
            }
            case ACCOUNTANT -> after instanceof Invoice i && before instanceof Invoice old
                    && !old.isCancelled() && sameInvoiceBase(old, i)
                    && paymentPrefix(old.getPayments(), i.getPayments());
        };
    }

    private boolean canDelete(User user, String type, Identifiable record) {
        if (!mayWrite(user, type)) return false;
        // Records are deactivated or cancelled rather than physically deleted.
        // The doctor's existing facade needs deletion only for an unfinished visit rollback.
        if (user.getRole() != Role.DOCTOR) return false;
        if (record instanceof Consultation c) return owns(user, c.getDoctorId()) && validVisit(c);
        if (record instanceof Prescription p)
            return p.getStatus() == Prescription.Status.PENDING
                    && owns(user, p.getDoctorId()) && activeVisit(user, p.getVisitId(), p.getPatientId());
        if (record instanceof Invoice i)
            return i.getPayments().isEmpty() && activeVisit(user, i.getId(), i.getPatientId());
        return false;
    }

    private boolean mayWrite(User user, String type) {
        return user != null && user.isActive() && user.getRole().canModify(type);
    }
    private boolean owns(User user, String doctorId) {
        return user.getDoctorId() != null && user.getDoctorId().equals(doctorId);
    }
    private boolean ownsAppointment(User user, String id) {
        Appointment a = appointments.apply(id);
        return a != null && owns(user, a.getDoctorId());
    }
    private boolean ownsVisit(User user, String id) {
        Consultation c = consultations.apply(id);
        return c != null && owns(user, c.getDoctorId());
    }
    private boolean validVisit(Consultation c) {
        Appointment a = appointments.apply(c.getAppointmentId());
        return a != null && a.getStatus() == AppointmentStatus.IN_PROGRESS
                && Objects.equals(a.getPatientId(), c.getPatientId())
                && Objects.equals(a.getDoctorId(), c.getDoctorId());
    }
    private boolean activeVisit(User user, String id, String patientId) {
        Consultation c = consultations.apply(id);
        return c != null && owns(user, c.getDoctorId())
                && Objects.equals(c.getPatientId(), patientId) && validVisit(c);
    }
    private boolean sameBooking(Appointment old, Appointment next) {
        return Objects.equals(old.getPatientId(), next.getPatientId())
                && Objects.equals(old.getDoctorId(), next.getDoctorId())
                && old.getDuration() == next.getDuration();
    }
    private boolean receptionistAppointment(Identifiable before, Appointment next) {
        if (before == null) return next.getStatus() == AppointmentStatus.BOOKED;
        if (!(before instanceof Appointment old) || !sameBooking(old, next)) return false;
        if (old.getStatus() == AppointmentStatus.BOOKED && next.getStatus() == AppointmentStatus.BOOKED)
            return true; // Rescheduling.
        return Objects.equals(old.getStartTime(), next.getStartTime())
                && old.getStatus().canMoveTo(next.getStatus())
                && (next.getStatus() == AppointmentStatus.CHECKED_IN
                    || next.getStatus() == AppointmentStatus.CANCELLED
                    || next.getStatus() == AppointmentStatus.NO_SHOW);
    }
    private boolean doctorAppointment(User user, Identifiable before, Appointment next) {
        return before instanceof Appointment old && owns(user, old.getDoctorId())
                && sameBooking(old, next) && Objects.equals(old.getStartTime(), next.getStartTime())
                && old.getStatus().canMoveTo(next.getStatus())
                && (next.getStatus() == AppointmentStatus.IN_PROGRESS
                    || next.getStatus() == AppointmentStatus.COMPLETED);
    }
    private boolean queueChange(Identifiable before, QueueEntry next, boolean doctor) {
        if (before == null) return !doctor && next.getStatus() == QueueEntry.Status.WAITING;
        if (!(before instanceof QueueEntry old)
                || !Objects.equals(old.getAppointmentId(), next.getAppointmentId())
                || !Objects.equals(old.getToken(), next.getToken())
                || !Objects.equals(old.getCheckInTime(), next.getCheckInTime())) return false;
        if (doctor && old.getPriority() != next.getPriority()) return false;
        return switch (old.getStatus()) {
            case WAITING -> next.getStatus() == QueueEntry.Status.CALLED
                    || (!doctor && next.getStatus() == QueueEntry.Status.WAITING);
            case CALLED -> next.getStatus() == QueueEntry.Status.WAITING
                    || next.getStatus() == QueueEntry.Status.NO_SHOW
                    || (doctor && next.getStatus() == QueueEntry.Status.IN_PROGRESS);
            case IN_PROGRESS -> doctor && next.getStatus() == QueueEntry.Status.COMPLETED;
            default -> false;
        };
    }

    private boolean samePrescription(Prescription old, Prescription next) {
        if (!Objects.equals(old.getPatientId(), next.getPatientId())
                || !Objects.equals(old.getDoctorId(), next.getDoctorId())
                || !Objects.equals(old.getDate(), next.getDate())
                || (old.getVisitId() != null && !Objects.equals(old.getVisitId(), next.getVisitId()))
                || old.getItems().size() != next.getItems().size()) return false;
        for (int j = 0; j < old.getItems().size(); j++) {
            PrescriptionItem a = old.getItems().get(j), b = next.getItems().get(j);
            if (!Objects.equals(a.getMedicationId(), b.getMedicationId())
                    || a.getQuantity() != b.getQuantity()
                    || !Objects.equals(a.getDosage(), b.getDosage())
                    || !Objects.equals(a.getFrequency(), b.getFrequency())
                    || !Objects.equals(a.getDuration(), b.getDuration())
                    || !Objects.equals(a.getInstructions(), b.getInstructions())) return false;
        }
        // Quantities/status may be restored by PharmacyService if dispensing fails.
        return true;
    }
    private boolean sameInvoiceBase(Invoice old, Invoice next) {
        if (!Objects.equals(old.getPatientId(), next.getPatientId())
                || old.getItems().size() > next.getItems().size()) return false;
        for (int j = 0; j < old.getItems().size(); j++) {
            InvoiceItem a = old.getItems().get(j), b = next.getItems().get(j);
            if (!Objects.equals(a.getDescription(), b.getDescription())
                    || a.getQuantity() != b.getQuantity()
                    || a.getUnitPrice().compareTo(b.getUnitPrice()) != 0) return false;
        }
        return true;
    }
    private boolean paymentPrefix(List<Payment> old, List<Payment> next) {
        if (old.size() > next.size()) return false;
        for (int j = 0; j < old.size(); j++) {
            Payment a = old.get(j), b = next.get(j);
            if (!Objects.equals(a.getReference(), b.getReference())
                    || a.getAmount().compareTo(b.getAmount()) != 0
                    || !Objects.equals(a.getMethod(), b.getMethod())
                    || !Objects.equals(a.getDate(), b.getDate())) return false;
        }
        return true;
    }
    private boolean samePayments(List<Payment> old, List<Payment> next) {
        return old.size() == next.size() && paymentPrefix(old, next);
    }
    private boolean sameDiscount(DiscountPolicy a, DiscountPolicy b) {
        if (a instanceof DiscountPolicy.NoDiscount && b instanceof DiscountPolicy.NoDiscount) return true;
        if (a instanceof DiscountPolicy.PercentDiscount x && b instanceof DiscountPolicy.PercentDiscount y)
            return x.getPercentage().compareTo(y.getPercentage()) == 0;
        if (a instanceof DiscountPolicy.FixedDiscount x && b instanceof DiscountPolicy.FixedDiscount y)
            return x.getAmount().compareTo(y.getAmount()) == 0;
        return false;
    }
}
