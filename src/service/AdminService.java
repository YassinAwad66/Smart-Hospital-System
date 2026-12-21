package service;

import data.Repository;
import java.io.*;
import java.nio.file.*;
import java.util.function.Supplier;
import java.util.function.Function;
import exceptions.HospitalException;
import model.*;
import java.time.LocalDateTime;
import java.util.*;
import validation.Validator;

public class AdminService {
    private final Repository<User> users;
    private final Repository<Doctor> doctors;
    private final Repository<Department> departments;
    private final Supplier<List<Appointment>> appointments;
    private final Repository<ActivityEntry> activity;
    private final Supplier<List<User>> loginUsers;
    private final Function<String, Doctor> loginDoctors;
    private final Path settingsFile;
    private User currentUser;

    public AdminService(Repository<User> users, Repository<Doctor> doctors,
                        Repository<Department> departments, Supplier<List<Appointment>> appointments,
                        Repository<ActivityEntry> activity, Supplier<List<User>> loginUsers,
                        Function<String, Doctor> loginDoctors, Path settingsFile) {
        this.users = users;
        this.doctors = doctors;
        this.departments = departments;
        this.appointments = appointments;
        this.activity = activity;
        this.loginUsers = loginUsers;
        this.loginDoctors = loginDoctors;
        this.settingsFile = settingsFile;
    }
    public User login(String username, String password) {
        currentUser = null;
        for (User user : loginUsers.get()) {
            if (user.getUsername().equalsIgnoreCase(username == null ? "" : username.trim())
                    && user.isActive() && user.checkPassword(password)) {
                if (user.getRole() == Role.DOCTOR) {
                    Doctor doctor = loginDoctors.apply(user.getDoctorId());
                    if (doctor == null || !doctor.isActive())
                        throw new HospitalException("Doctor account is unavailable.");
                }
                currentUser = new User(user);
                log("Logged in");
                return getCurrentUser();
            }
        }
        throw new HospitalException("Invalid username or password, or inactive account.");
    }
    public void logout() {
        if (currentUser != null) log("Logged out");
        currentUser = null;
    }
    public User getCurrentUser() { return currentUser == null ? null : new User(currentUser); }
    private void requireAdmin() {
        if (currentUser == null || !currentUser.isActive() || currentUser.getRole() != Role.ADMIN)
            throw new HospitalException("Administrator permission is required.");
    }
    public List<User> getUsers() {
        requireAdmin();
        return users.findAll().stream().map(User::new).toList();
    }
    public List<Doctor> getDoctors() { return doctors.findAll().stream().map(Doctor::new).toList(); }
    public List<Doctor> getActiveDoctors() { return getDoctors().stream().filter(Doctor::isActive).toList(); }
    public List<Department> getDepartments() { return departments.findAll(); }
    public List<ActivityEntry> getActivity() { requireAdmin(); return activity.findAll(); }

    public String nextUserId() {
        requireAdmin();
        return IdGenerator.next("U", users.findAll());
    }

    public String nextDoctorId() {
        requireAdmin();
        return IdGenerator.next("D", doctors.findAll());
    }

    public String nextDepartmentId() {
        requireAdmin();
        return IdGenerator.next("DEP", departments.findAll());
    }

    public void saveUser(User user) {
        requireAdmin();
        if (user == null) throw new HospitalException("User is required.");
        for (User other : users.findAll()) {
            if (!other.getId().equals(user.getId()) && other.getUsername().equalsIgnoreCase(user.getUsername()))
                throw new HospitalException("Username already exists.");
            if (user.isActive() && user.getRole() == Role.DOCTOR && other.isActive()
                    && other.getRole() == Role.DOCTOR && !other.getId().equals(user.getId())
                    && Objects.equals(user.getDoctorId(), other.getDoctorId()))
                throw new HospitalException("This doctor already has an active account.");
        }
        if (user.isActive() && user.getRole() == Role.DOCTOR) {
            Doctor doctor = doctors.findById(user.getDoctorId());
            if (doctor == null || !doctor.isActive()) throw new HospitalException("Select an active doctor.");
        }
        if (user.getId().equals(currentUser.getId()) && (!user.isActive() || user.getRole() != Role.ADMIN))
            throw new HospitalException("You cannot remove your own administrator access.");
        users.save(new User(user));
        if (user.getId().equals(currentUser.getId())) currentUser = new User(user);
    }
    public void deactivateUser(String id) {
        requireAdmin();
        User existing = users.findById(id);
        if (existing == null) throw new HospitalException("User not found.");
        User copy = new User(existing);
        copy.setActive(false);
        saveUser(copy);
    }

   public void saveDoctor(Doctor doctor) {
    requireAdmin();

    if (doctor == null)
        throw new HospitalException("Doctor is required.");

    String error = Validator.firstError(
            Validator.name(doctor.getName(), "Doctor name"),
            Validator.phone(doctor.getPhone()));

    if (error != null)
        throw new HospitalException(error);

    if (departments.findById(doctor.getDepartmentId()) == null)
        throw new HospitalException("Department not found.");

    for (Appointment a : doctorAppointments(doctor.getId())) {

        if (a.getStatus() == AppointmentStatus.CANCELLED
                || a.getStatus() == AppointmentStatus.NO_SHOW
                || a.getStatus() == AppointmentStatus.COMPLETED)
            continue;

        if (!doctor.isActive())
            throw new HospitalException(
                    "Cannot deactivate a doctor with pending appointments.");

        LocalDateTime start = a.getStartTime();

        if (!start.isAfter(LocalDateTime.now()))
            continue;

        if (!doctor.getWorkingDays().contains(start.getDayOfWeek())
                || start.toLocalTime().isBefore(doctor.getStartTime())
                || a.getEndTime().isAfter(
                        start.toLocalDate().atTime(doctor.getEndTime()))
                || a.getDuration() != doctor.getSlotMinutes())

            throw new HospitalException(
                    "New schedule conflicts with existing appointments.");
    }

    doctors.save(new Doctor(doctor));
}
    public List<Appointment> doctorAppointments(String id) {
        requireAdmin();
        return appointments.get().stream().filter(a -> a.getDoctorId().equals(id)).toList();
    }
    public long futureAppointments(String id) {
        return doctorAppointments(id).stream().filter(a -> a.getStartTime().isAfter(LocalDateTime.now())
                && a.getStatus() != AppointmentStatus.CANCELLED
                && a.getStatus() != AppointmentStatus.NO_SHOW
                && a.getStatus() != AppointmentStatus.COMPLETED).count();
    }
    public void deactivateDoctor(String id) {
        requireAdmin();
        Doctor doctor = doctors.findById(id);
        if (doctor == null) throw new HospitalException("Doctor not found.");
        Doctor copy = new Doctor(doctor);
        copy.setActive(false);
        saveDoctor(copy);
    }
    public void saveDepartment(Department department) {
        requireAdmin();
        if (department == null) throw new HospitalException("Department is required.");
        for (Department other : departments.findAll()) {
            if (!other.getId().equals(department.getId()) && other.getName().equalsIgnoreCase(department.getName()))
                throw new HospitalException("Department already exists.");
        }
        departments.save(department);
    }

    // Hospital settings.
    public Properties loadSettings() {
        Properties values = new Properties();
        values.setProperty("hospitalName", "Smart Hospital");
        values.setProperty("tokenPrefix", "Q");
        if (Files.exists(settingsFile)) {
            try (InputStream in = Files.newInputStream(settingsFile)) {
                values.load(in);
            } catch (IOException | IllegalArgumentException e) {
                throw new HospitalException("Cannot load hospital settings.", e);
            }
        }
        return values;
    }

    public void saveSettings(String hospitalName, String tokenPrefix) {
        requireAdmin();
        if (hospitalName == null || hospitalName.isBlank())
            throw new HospitalException("Hospital name is required.");
        if (tokenPrefix == null || !tokenPrefix.trim().matches("[A-Za-z]{1,5}"))
            throw new HospitalException("Token prefix must contain 1-5 letters.");
        Properties values = loadSettings();
        values.setProperty("hospitalName", hospitalName.trim());
        values.setProperty("tokenPrefix", tokenPrefix.trim().toUpperCase(Locale.ROOT));
        Path temp = settingsFile.resolveSibling(settingsFile.getFileName() + ".tmp");
        try {
            try (OutputStream out = Files.newOutputStream(temp)) {
                values.store(out, "Hospital settings");
            }
            Files.move(temp, settingsFile, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new HospitalException("Cannot save hospital settings.", e);
        }
        log("Updated hospital settings");
    }

    private void log(String text) {
        try {
            activity.save(new ActivityEntry(IdGenerator.next("ACT", activity.findAll()),
                    currentUser.getUsername(), text));
        }
        catch (HospitalException e) { System.err.println("Could not write activity: " + e.getMessage()); }
    }
}
