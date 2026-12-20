package data;

import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.function.Function;

import exceptions.HospitalException;
import model.*;

public class FileRepository<T extends Identifiable> implements Repository<T> {
    private final Path file;
    private final CsvCodec<T> codec;
    private List<T> items;

    public FileRepository(Path file) {
        this(file, null);
    }

    private FileRepository(Path file, CsvCodec<T> codec) {
        this.file = file;
        this.codec = codec;
        this.items = readFile();
    }

    public static FileRepository<User> users(Path file) {
        return new FileRepository<>(file, USER_CODEC);
    }

    public static FileRepository<Patient> patients(Path file) {
        return new FileRepository<>(file, PATIENT_CODEC);
    }

    public static FileRepository<Appointment> appointments(Path file) {
        return new FileRepository<>(file, APPOINTMENT_CODEC);
    }

    public static FileRepository<Doctor> doctors(Path file) {
        return new FileRepository<>(file, DOCTOR_CODEC);
    }

    public static FileRepository<Department> departments(Path file) {
        return new FileRepository<>(file, DEPARTMENT_CODEC);
    }

    public static FileRepository<Medication> medications(Path file) {
        return new FileRepository<>(file, MEDICATION_CODEC);
    }

    @Override
    public void save(T item) {
        List<T> copy = new ArrayList<>(items);
        int index = indexOf(item.getId());
        if (index == -1) {
            copy.add(item);
        } else {
            copy.set(index, item);
        }
        writeFile(copy);
        items = copy;
    }

    @Override
    public T findById(String id) {
        int index = indexOf(id);
        return index == -1 ? null : items.get(index);
    }

    @Override
    public List<T> findAll() {
        return new ArrayList<>(items);
    }

    @Override
    public void delete(String id) {
        int index = indexOf(id);
        if (index == -1) return;
        List<T> copy = new ArrayList<>(items);
        copy.remove(index);
        writeFile(copy);
        items = copy;
    }

    private int indexOf(String id) {
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).getId().equals(id)) return i;
        }
        return -1;
    }

    @SuppressWarnings("unchecked")
    private List<T> readFile() {
        if (codec != null) return readSimpleCsv();
        if (!Files.exists(file)) {
            return new ArrayList<>();
        }
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String header = reader.readLine();
            if (!"id,serializedObject".equals(header)) {
                throw new HospitalException("Invalid CSV header in " + file);
            }
            List<T> result = new ArrayList<>();
            String row;
            while ((row = reader.readLine()) != null) {
                if (row.isBlank()) continue;
                int separator = row.indexOf(',');
                if (separator == -1) {
                    throw new HospitalException("Invalid CSV row in " + file);
                }
                byte[] bytes = Base64.getDecoder().decode(row.substring(separator + 1));
                try (ObjectInputStream in =
                             new ObjectInputStream(new ByteArrayInputStream(bytes))) {
                    result.add((T) in.readObject());
                }
            }
            return result;
        } catch (IOException | ClassNotFoundException | IllegalArgumentException e) {
            throw new HospitalException("Cannot read " + file, e);
        }
    }

    private List<T> readSimpleCsv() {
        if (!Files.exists(file)) return new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String header = reader.readLine();
            if (header == null || !header.equals(String.join(",", codec.headers()))) {
                throw new HospitalException("Invalid CSV header in " + file);
            }
            List<T> result = new ArrayList<>();
            String row;
            while ((row = reader.readLine()) != null) {
                if (row.isBlank()) continue;
                result.add(codec.fromCsv().apply(List.of(row.split(",", -1))));
            }
            return result;
        } catch (IOException | IllegalArgumentException e) {
            throw new HospitalException("Cannot read " + file, e);
        }
    }

    private void writeFile(List<T> list) {
        if (codec != null) {
            writeSimpleCsv(list);
        } else {
            writeSerializedCsv(list);
        }
    }

    private void writeSerializedCsv(List<T> list) {
        Path temp = Path.of(file + ".tmp");
        try {
            try (BufferedWriter writer =
                         Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                writer.write("id,serializedObject");
                writer.newLine();
                for (T item : list) {
                    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                    try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
                        out.writeObject(item);
                    }
                    writer.write(item.getId());
                    writer.write(',');
                    writer.write(Base64.getEncoder().encodeToString(bytes.toByteArray()));
                    writer.newLine();
                }
            }
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new HospitalException("Cannot save " + file, e);
        }
    }

    private void writeSimpleCsv(List<T> list) {
        Path temp = Path.of(file + ".tmp");
        try {
            try (BufferedWriter writer =
                         Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                writer.write(String.join(",", codec.headers()));
                writer.newLine();
                for (T item : list) {
                    writer.write(String.join(",", codec.toCsv().apply(item)));
                    writer.newLine();
                }
            }
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new HospitalException("Cannot save " + file, e);
        }
    }

    private record CsvCodec<T>(
            List<String> headers,
            Function<T, List<String>> toCsv,
            Function<List<String>, T> fromCsv) {}

    private static final CsvCodec<User> USER_CODEC = new CsvCodec<>(
            List.of("id", "username", "password", "role", "doctorId", "active"),
            user -> List.of(user.getId(), user.getUsername(), user.getPassword(),
                    user.getRole().name(), nullToEmpty(user.getDoctorId()),
                    Boolean.toString(user.isActive())),
            values -> {
                requireColumns(values, 6);
                return new User(values.get(0), values.get(1), values.get(2),
                        Role.valueOf(values.get(3)), emptyToNull(values.get(4)),
                        Boolean.parseBoolean(values.get(5)));
            });

    private static final CsvCodec<Patient> PATIENT_CODEC = new CsvCodec<>(
            List.of("id", "name", "phone", "address", "birthDate",
                    "emergencyContact", "allergies", "active"),
            patient -> List.of(patient.getId(), patient.getName(), patient.getPhone(),
                    nullToEmpty(patient.getAddress()), patient.getBirthDate().toString(),
                    nullToEmpty(patient.getEmergencyContact()),
                    nullToEmpty(patient.getAllergies()),
                    Boolean.toString(patient.isActive())),
            values -> {
                requireColumns(values, 8);
                return new Patient(values.get(0), values.get(1), values.get(2),
                        emptyToNull(values.get(3)), LocalDate.parse(values.get(4)),
                        emptyToNull(values.get(5)), emptyToNull(values.get(6)),
                        Boolean.parseBoolean(values.get(7)));
            });

    private static final CsvCodec<Appointment> APPOINTMENT_CODEC = new CsvCodec<>(
            List.of("id", "patientId", "doctorId", "startTime", "duration", "status"),
            appointment -> List.of(appointment.getId(), appointment.getPatientId(),
                    appointment.getDoctorId(), appointment.getStartTime().toString(),
                    Integer.toString(appointment.getDuration()),
                    appointment.getStatus().name()),
            values -> {
                requireColumns(values, 6);
                return new Appointment(values.get(0), values.get(1), values.get(2),
                        LocalDateTime.parse(values.get(3)),
                        Integer.parseInt(values.get(4)),
                        AppointmentStatus.valueOf(values.get(5)));
            });

    private static final CsvCodec<Doctor> DOCTOR_CODEC = new CsvCodec<>(
            List.of("id", "name", "phone", "departmentId", "specialty", "workingDays",
                    "startTime", "endTime", "slotMinutes", "fee", "active"),
            doctor -> List.of(doctor.getId(), doctor.getName(), doctor.getPhone(),
                    doctor.getDepartmentId(), doctor.getSpecialty(),
                    String.join(";", doctor.getWorkingDays().stream()
                            .map(DayOfWeek::name).toList()),
                    doctor.getStartTime().toString(), doctor.getEndTime().toString(),
                    Integer.toString(doctor.getSlotMinutes()),
                    doctor.getFee().toPlainString(),
                    Boolean.toString(doctor.isActive())),
            values -> {
                requireColumns(values, 11);
                return new Doctor(values.get(0), values.get(1), values.get(2),
                        values.get(3), values.get(4), parseDays(values.get(5)),
                        LocalTime.parse(values.get(6)), LocalTime.parse(values.get(7)),
                        Integer.parseInt(values.get(8)), new BigDecimal(values.get(9)),
                        Boolean.parseBoolean(values.get(10)));
            });

    private static final CsvCodec<Department> DEPARTMENT_CODEC = new CsvCodec<>(
            List.of("id", "name"),
            department -> List.of(department.getId(), department.getName()),
            values -> {
                requireColumns(values, 2);
                return new Department(values.get(0), values.get(1));
            });

    private static final CsvCodec<Medication> MEDICATION_CODEC = new CsvCodec<>(
            List.of("id", "name", "category", "stock", "reorderLevel", "price"),
            medication -> List.of(medication.getId(), medication.getName(),
                    medication.getCategory(), Integer.toString(medication.getStock()),
                    Integer.toString(medication.getReorderLevel()),
                    medication.getPrice().toPlainString()),
            values -> {
                requireColumns(values, 6);
                return new Medication(values.get(0), values.get(1), values.get(2),
                        Integer.parseInt(values.get(3)), Integer.parseInt(values.get(4)),
                        new BigDecimal(values.get(5)));
            });

    private static void requireColumns(List<String> values, int count) {
        if (values.size() != count) {
            throw new IllegalArgumentException("Expected " + count + " CSV columns");
        }
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private static String emptyToNull(String value) {
        return value.isEmpty() ? null : value;
    }

    private static Set<DayOfWeek> parseDays(String value) {
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        for (String day : value.split(";")) {
            days.add(DayOfWeek.valueOf(day));
        }
        return days;
    }
}
