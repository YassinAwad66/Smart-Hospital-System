package data;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import model.*;

/** Creates CSV repositories for hospital entities. */
public final class RepositoryFactory {
    private RepositoryFactory() {}

      public static FileRepository<User> users(Path file) {
    boolean[] migrated = {false};

    FileRepository<User> repository = new FileRepository<>(file,
        List.of("id", "username", "password", "role", "doctorId", "active"),
        u -> List.of(u.getId(), u.getUsername(), u.getPasswordHash(),
                u.getRole().name(), blank(u.getDoctorId()),
                String.valueOf(u.isActive())),
        v -> {
            if (!User.isPasswordHash(v.get(2)))
                migrated[0] = true;

            return User.fromStoredPassword(v.get(0), v.get(1), v.get(2),
                    Role.valueOf(v.get(3)), nullIfEmpty(v.get(4)),
                    Boolean.parseBoolean(v.get(5)));
        });

    if (migrated[0] && !repository.findAll().isEmpty())
        repository.save(repository.findAll().get(0));

    return repository;
}

        public static FileRepository<Patient> patients(Path file) {
        return new FileRepository<>(file,
                List.of("id", "name", "phone", "address", "birthDate",
                        "emergencyContact", "allergies", "active"),
                p -> List.of(p.getId(), p.getName(), p.getPhone(), blank(p.getAddress()),
                        p.getBirthDate().toString(), blank(p.getEmergencyContact()),
                        blank(p.getAllergies()), String.valueOf(p.isActive())),
                v -> new Patient(v.get(0), v.get(1), v.get(2), nullIfEmpty(v.get(3)),
                        LocalDate.parse(v.get(4)), nullIfEmpty(v.get(5)), nullIfEmpty(v.get(6)),
                        Boolean.parseBoolean(v.get(7))));
    }

        public static FileRepository<Doctor> doctors(Path file) {
        return new FileRepository<>(file,
                List.of("id", "name", "phone", "departmentId", "specialty", "workingDays",
                        "startTime", "endTime", "slotMinutes", "fee", "active"),
                d -> List.of(d.getId(), d.getName(), d.getPhone(), d.getDepartmentId(),
                        d.getSpecialty(),
                        String.join(";", d.getWorkingDays().stream().map(DayOfWeek::name).toList()),
                        d.getStartTime().toString(), d.getEndTime().toString(),
                        String.valueOf(d.getSlotMinutes()), d.getFee().toPlainString(),
                        String.valueOf(d.isActive())),
                v -> new Doctor(v.get(0), v.get(1), v.get(2), v.get(3), v.get(4), days(v.get(5)),
                        LocalTime.parse(v.get(6)), LocalTime.parse(v.get(7)),
                        Integer.parseInt(v.get(8)), new BigDecimal(v.get(9)),
                        Boolean.parseBoolean(v.get(10))));
    }

        public static FileRepository<Department> departments(Path file) {
        return new FileRepository<>(file,
                List.of("id", "name"),
                d -> List.of(d.getId(), d.getName()),
                v -> new Department(v.get(0), v.get(1)));
    }

        public static FileRepository<Medication> medications(Path file) {
        return new FileRepository<>(file,
                List.of("id", "name", "category", "stock", "reorderLevel", "price"),
                m -> List.of(m.getId(), m.getName(), m.getCategory(), String.valueOf(m.getStock()),
                        String.valueOf(m.getReorderLevel()), m.getPrice().toPlainString()),
                v -> new Medication(v.get(0), v.get(1), v.get(2), Integer.parseInt(v.get(3)),
                        Integer.parseInt(v.get(4)), new BigDecimal(v.get(5))));
    }

        public static FileRepository<Appointment> appointments(Path file) {
        return new FileRepository<>(file,
                List.of("id", "patientId", "doctorId", "startTime", "duration", "status"),
                a -> List.of(a.getId(), a.getPatientId(), a.getDoctorId(),
                        a.getStartTime().toString(), String.valueOf(a.getDuration()),
                        a.getStatus().name()),
                v -> new Appointment(v.get(0), v.get(1), v.get(2), LocalDateTime.parse(v.get(3)),
                        Integer.parseInt(v.get(4)), AppointmentStatus.valueOf(v.get(5))));
    }

        public static FileRepository<ActivityEntry> activity(Path file) {
        return new FileRepository<>(file,
                List.of("id", "time", "username", "text"),
                a -> List.of(a.getId(), a.getTime().toString(), a.getUsername(), a.getText()),
                v -> new ActivityEntry(v.get(0), LocalDateTime.parse(v.get(1)), v.get(2), v.get(3)));
    }

        public static FileRepository<QueueEntry> queue(Path file) {
        return new FileRepository<>(file,
                List.of("id", "token", "appointmentId", "priority", "status",
                        "checkInTime", "queueOrderTime", "missedCalls"),
                q -> List.of(q.getId(), q.getToken(), q.getAppointmentId(), q.getPriority().name(),
                        q.getStatus().name(), q.getCheckInTime().toString(),
                        q.getQueueOrderTime().toString(), String.valueOf(q.getMissedCalls())),
                v -> {
                    QueueEntry q = new QueueEntry(v.get(0), v.get(1), v.get(2),
                            QueueEntry.Priority.valueOf(v.get(3)), LocalDateTime.parse(v.get(5)));
                    q.setStatus(QueueEntry.Status.valueOf(v.get(4)));
                    q.setQueueOrderTime(LocalDateTime.parse(v.get(6)));
                    for (int i = Integer.parseInt(v.get(7)); i > 0; i--) q.incrementMissedCalls();
                    return q;
                });
    }

        public static FileRepository<Consultation> consultations(Path file) {
        return new FileRepository<>(file,
                List.of("id", "patientId", "doctorId", "appointmentId", "date",
                        "symptoms", "vitals", "diagnosis", "notes", "tests"),
                c -> List.of(c.getId(), c.getPatientId(), c.getDoctorId(), c.getAppointmentId(),
                        blank(c.getDate()), blank(c.getSymptoms()), blank(c.getVitals()),
                        blank(c.getDiagnosis()), blank(c.getNotes()), blank(c.getTests())),
                v -> new Consultation(v.get(0), v.get(1), v.get(2), v.get(3), v.get(4),
                        v.get(5), v.get(6), v.get(7), v.get(8), v.get(9)));
    }

        public static FileRepository<Prescription> prescriptions(Path file) {
        return new FileRepository<>(file,
                List.of("id", "patientId", "doctorId", "visitId", "date", "status",
                        "rejectionReason", "items"),
                p -> List.of(p.getId(), p.getPatientId(), p.getDoctorId(), blank(p.getVisitId()),
                        p.getDate().toString(), p.getStatus().name(), blank(p.getRejectionReason()),
                        pack(p.getItems().stream().map(i -> pack(List.of(i.getMedicationId(),
                                String.valueOf(i.getQuantity()), String.valueOf(i.getDispensed()),
                                i.getDosage(), i.getFrequency(), i.getDuration(),
                                i.getInstructions()), '|')).toList(), ';')),
                v -> Prescription.restore(v.get(0), v.get(1), v.get(2),
                        unpack(v.get(7), ';').stream().map(RepositoryFactory::prescriptionItem).toList(),
                        LocalDate.parse(v.get(4)), nullIfEmpty(v.get(3)),
                        Prescription.Status.valueOf(v.get(5)), nullIfEmpty(v.get(6))));
    }

        public static FileRepository<Invoice> invoices(Path file) {
        return new FileRepository<>(file,
                List.of("id", "patientId", "discount", "cancellationReason", "cancelledOn",
                        "items", "payments"),
                inv -> List.of(inv.getId(), inv.getPatientId(), discount(inv.getDiscountPolicy()),
                        blank(inv.getCancellationReason()),
                        inv.getCancelledOn() == null ? "" : inv.getCancelledOn().toString(),
                        pack(inv.getItems().stream().map(i -> pack(List.of(i.getDescription(),
                                String.valueOf(i.getQuantity()), i.getUnitPrice().toPlainString()),
                                '|')).toList(), ';'),
                        pack(inv.getPayments().stream().map(p -> pack(List.of(p.getReference(),
                                p.getAmount().toPlainString(), p.getMethod(),
                                p.getDate().toString()), '|')).toList(), ';')),
                v -> Invoice.restore(v.get(0), v.get(1),
                        unpack(v.get(5), ';').stream().map(RepositoryFactory::invoiceItem).toList(),
                        unpack(v.get(6), ';').stream().map(RepositoryFactory::payment).toList(),
                        discount(v.get(2)), nullIfEmpty(v.get(3)),
                        v.get(4).isEmpty() ? null : LocalDate.parse(v.get(4))));
    }

    // ---- Small helpers ----


    private static PrescriptionItem prescriptionItem(String text) {
        List<String> f = unpack(text, '|');
        return PrescriptionItem.restore(f.get(0), Integer.parseInt(f.get(1)),
                Integer.parseInt(f.get(2)), f.get(3), f.get(4), f.get(5), f.get(6));
    }

    private static InvoiceItem invoiceItem(String text) {
        List<String> f = unpack(text, '|');
        return new InvoiceItem(f.get(0), Integer.parseInt(f.get(1)), new BigDecimal(f.get(2)));
    }

    private static Payment payment(String text) {
        List<String> f = unpack(text, '|');
        return new Payment(f.get(0), new BigDecimal(f.get(1)), f.get(2), LocalDate.parse(f.get(3)));
    }

    private static String discount(DiscountPolicy policy) {
        if (policy instanceof DiscountPolicy.PercentDiscount p)
            return pack(List.of("PERCENT", p.getPercentage().toPlainString()), '|');
        if (policy instanceof DiscountPolicy.FixedDiscount f)
            return pack(List.of("FIXED", f.getAmount().toPlainString()), '|');
        return "NONE";
    }

    private static DiscountPolicy discount(String text) {
        List<String> f = unpack(text, '|');
        return switch (f.get(0)) {
            case "PERCENT" -> new DiscountPolicy.PercentDiscount(new BigDecimal(f.get(1)));
            case "FIXED" -> new DiscountPolicy.FixedDiscount(new BigDecimal(f.get(1)));
            default -> new DiscountPolicy.NoDiscount();
        };
    }

    private static Set<DayOfWeek> days(String text) {
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        for (String day : text.split(";")) days.add(DayOfWeek.valueOf(day));
        return days;
    }

    private static String blank(String value) {
        return value == null ? "" : value;
    }

    private static String nullIfEmpty(String value) {
        return value.isEmpty() ? null : value;
    }

    /** Joins parts with a separator, escaping '\' and the separator inside each part. */
    private static String pack(List<String> parts, char separator) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) out.append(separator);
            for (char c : parts.get(i).toCharArray()) {
                if (c == '\\' || c == separator) out.append('\\');
                out.append(c);
            }
        }
        return out.toString();
    }

    private static List<String> unpack(String text, char separator) {
        List<String> parts = new ArrayList<>();
        if (text.isEmpty()) return parts;
        StringBuilder part = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\' && i + 1 < text.length()) {
                part.append(text.charAt(++i));
            } else if (c == separator) {
                parts.add(part.toString());
                part.setLength(0);
            } else {
                part.append(c);
            }
        }
        parts.add(part.toString());
        return parts;
    }


}



