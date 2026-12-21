import javax.swing.*;
import java.nio.file.*;
import java.io.IOException;
import java.util.Arrays;
import java.util.function.Supplier;
import data.*;
import model.*;
import service.*;
import gui.*;
import exceptions.HospitalException;

public class Main {
    private static final Path DATABASE = Path.of("database");

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Main::start);
    }

    private static void start() {
        try {
            Files.createDirectories(DATABASE);
            // One FileRepository per entity. All services share the same objects.
            Repository<User> rawUsers = RepositoryFactory.users(DATABASE.resolve("users.csv"));
            Repository<ActivityEntry> logs = RepositoryFactory.activity(DATABASE.resolve("activity.csv"));

            // First-run administrator is created before enabling write permission checks.
            if (rawUsers.findAll().isEmpty()) {
                JPasswordField password = new JPasswordField(20);
                JPanel form = new JPanel(new java.awt.GridLayout(0, 1));
                form.add(new JLabel("Create the admin password (at least 8 characters)."));
                form.add(password);
                while (rawUsers.findAll().isEmpty()) {
                    if (JOptionPane.showConfirmDialog(null, form, "First run setup",
                            JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
                    char[] chars = password.getPassword();
                    try {
                        rawUsers.save(new User("U-ADMIN", "admin", new String(chars), Role.ADMIN, null, true));
                    } catch (HospitalException e) {
                        UIKit.showError(null, e.getMessage());
                    } finally {
                        Arrays.fill(chars, '\0');
                        password.setText("");
                    }
                }
            }

            // The supplier reads the current session whenever the proxy checks access.
            AdminService[] session = new AdminService[1];
            Supplier<User> current = () -> session[0] == null ? null : session[0].getCurrentUser();

            Repository<Doctor> rawDoctors =
                    RepositoryFactory.doctors(DATABASE.resolve("doctors.csv"));
            Repository<Appointment> rawAppointments =
                    RepositoryFactory.appointments(DATABASE.resolve("appointments.csv"));
            Repository<Consultation> rawConsultations =
                    RepositoryFactory.consultations(DATABASE.resolve("consultations.csv"));
            Repository<User> users = protect(rawUsers, logs, current, "User", rawAppointments, rawConsultations);
            Repository<Doctor> doctors = protect(rawDoctors, logs, current, "Doctor", rawAppointments, rawConsultations);
            Repository<Department> departments = protect(
                    RepositoryFactory.departments(DATABASE.resolve("departments.csv")),
                    logs, current, "Department", rawAppointments, rawConsultations);
            Repository<Patient> patients = protect(
                    RepositoryFactory.patients(DATABASE.resolve("patients.csv")),
                    logs, current, "Patient", rawAppointments, rawConsultations);
            AuthorizedRepository<Appointment> appointments = protect(rawAppointments, logs, current, "Appointment", rawAppointments, rawConsultations);
            Repository<QueueEntry> queue = protect(
                    RepositoryFactory.queue(DATABASE.resolve("queue.csv")),
                    logs, current, "QueueEntry", rawAppointments, rawConsultations);
            Repository<Consultation> consultations = protect(rawConsultations, logs, current, "Consultation", rawAppointments, rawConsultations);
            Repository<Medication> medications = protect(
                    RepositoryFactory.medications(DATABASE.resolve("medications.csv")),
                    logs, current, "Medication", rawAppointments, rawConsultations);
            Repository<Prescription> prescriptions = protect(
                    RepositoryFactory.prescriptions(DATABASE.resolve("prescriptions.csv")),
                    logs, current, "Prescription", rawAppointments, rawConsultations);
            Repository<Invoice> invoices = protect(
                    RepositoryFactory.invoices(DATABASE.resolve("invoices.csv")),
                    logs, current, "Invoice", rawAppointments, rawConsultations);

            AdminService admin = new AdminService(users, doctors, departments, appointments::findAll, logs,
                    rawUsers::findAll, rawDoctors::findById, DATABASE.resolve("settings.properties"));
            session[0] = admin;
            PatientService patientService = new PatientService(patients);
            AppointmentService appointmentService = new AppointmentService(appointments, patients, doctors, departments);
            QueueService queueService = new QueueService(queue, appointments);
            // The team QueueService currently uses a fixed token prefix.
            BillingService billingService = new BillingService(invoices);
            PharmacyService pharmacyService = new PharmacyService(medications, prescriptions, billingService);
            ConsultationService consultationService = new ConsultationService(consultations, appointmentService,
                    pharmacyService, billingService, patientService);
            DashboardService dashboardService = new DashboardService(appointments, billingService, pharmacyService);
            ReportService reportService = new ReportService(appointments, billingService);

            LoginFrame login = new LoginFrame(admin, user -> {
                MainFrame main = new MainFrame(admin, appointmentService, patientService, queueService,
                        consultationService, pharmacyService, billingService, dashboardService, reportService,
                        Main::start);
                main.setVisible(true);
            });
            login.setVisible(true);
        } catch (IOException | HospitalException e) {
            UIKit.showError(null, "Cannot start application: " + e.getMessage());
        }
    }

    private static <T extends Identifiable> AuthorizedRepository<T> protect(Repository<T> repository,
            Repository<ActivityEntry> logs, Supplier<User> session, String type, Repository<Appointment> rawAppointments, Repository<Consultation> rawConsultations) {
        Repository<T> decorator = new ActivityLogRepository<>(repository, logs::save, session,
                () -> IdGenerator.next("ACT", logs.findAll()), type);
        return new AuthorizedRepository<>(decorator, session, type, rawAppointments::findById, rawConsultations::findById);
    }
}
