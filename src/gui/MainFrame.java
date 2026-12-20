package gui;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.function.Supplier;
import model.*;
import service.*;
import exceptions.HospitalException;

public class MainFrame extends JFrame {
    private final AdminService admin;
    private final User user;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JPanel sidebar = UIKit.createSidebar();
    private final JLabel heading = new JLabel();
    private boolean first = true;

    public MainFrame(AdminService admin, AppointmentService appointments, PatientService patients,
                     QueueService queue, ConsultationService consultations, PharmacyService pharmacy,
                     BillingService billing, DashboardService dashboard, ReportService reports,
                     Runnable afterLogout) {
        this.admin = admin;
        this.user = admin.getCurrentUser();
        if (user == null) throw new HospitalException("Please log in first.");
        setTitle(admin.loadSettings().getProperty("hospitalName"));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1300, 820);
        setMinimumSize(new Dimension(960, 640));
        setLocationRelativeTo(null);
        sidebar.setPreferredSize(new Dimension(210, 0));
        JLabel brand = new JLabel("Smart Hospital");
        UIKit.styleHeading(brand);
        sidebar.add(brand);
        JLabel account = new JLabel(user.getUsername() + " | " + user.getRole());
        UIKit.styleSecondaryLabel(account);
        sidebar.add(account);
        sidebar.add(Box.createVerticalStrut(18));

        addScreen("Dashboard", () -> new DashboardPanel(dashboard));
        addScreen("Users", () -> new UsersPanel(admin));
        addScreen("Doctors", () -> new DoctorsPanel(admin));
        addScreen("Patients", () -> new PatientsPanel(patients, appointments));
        addScreen("Appointments", () -> new AppointmentsPanel(appointments, patients));
        addScreen("Queue", () -> new QueuePanel(queue, admin.getActiveDoctors()));
        addScreen("Schedule", () -> schedule(appointments));
        addScreen("Consultation", () -> new ConsultationPanel(consultations, appointments, patients,
                pharmacy, queue, user.getDoctorId()));
        addScreen("Pharmacy", () -> new PharmacyPanel(pharmacy));
        addScreen("Billing", () -> new BillingPanel(billing));
        addScreen("Reports", () -> new ReportsPanel(reports));
        addScreen("Activity", this::activity);

        sidebar.add(Box.createVerticalGlue());
        JButton logout = new JButton("Logout");
        UIKit.styleDangerButton(logout);
        logout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        logout.addActionListener(e -> {
            admin.logout();
            dispose();
            afterLogout.run();
        });
        sidebar.add(logout);
        JPanel top = UIKit.createCard(new BorderLayout());
        UIKit.styleTitle(heading);
        top.add(heading);
        JPanel main = new JPanel(new BorderLayout(10, 10));
        UIKit.stylePanel(main);
        main.add(top, BorderLayout.NORTH);
        main.add(content, BorderLayout.CENTER);
        add(sidebar, BorderLayout.WEST);
        add(main, BorderLayout.CENTER);
    }

    private void addScreen(String name, Supplier<JComponent> factory) {
        if (!user.getRole().canOpen(name)) return;
        JButton button = new JButton(name);
        UIKit.styleNavigationButton(button, false);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(button);
        sidebar.add(Box.createVerticalStrut(5));
        // Create each screen only when opened. Keep it for this session.
        final JComponent[] panel = {null};
        Runnable open = () -> {
            try {
                if (panel[0] == null || name.equals("Schedule") || name.equals("Activity")) {
                    if (panel[0] != null) content.remove(panel[0]);
                    panel[0] = factory.get();
                    content.add(panel[0], name);
                }
                if (panel[0] instanceof UsersPanel users) users.refresh();
                if (panel[0] instanceof DoctorsPanel doctors) doctors.refresh();
                if (panel[0] instanceof AppointmentsPanel appointmentPanel) appointmentPanel.refresh();
                heading.setText(name);
                cards.show(content, name);
                content.revalidate();
                content.repaint();
            } catch (HospitalException e) {
                UIKit.showError(this, e.getMessage());
            }
        };
        button.addActionListener(e -> open.run());
        if (first) {
            first = false;
            open.run();
        }
    }
    private DefaultTableModel readOnly(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
    }
    private JScrollPane table(DefaultTableModel model) {
        JTable table = new JTable(model);
        UIKit.styleTable(table);
        JScrollPane scroll = new JScrollPane(table);
        return scroll;
    }
    private JScrollPane activity() {
        DefaultTableModel rows = readOnly("Time", "Username", "Activity");
        java.util.List<ActivityEntry> entries = new java.util.ArrayList<>(admin.getActivity());
        entries.sort(java.util.Comparator.comparing(ActivityEntry::getTime).reversed());
        for (ActivityEntry entry : entries) rows.addRow(new Object[]{entry.getTime(), entry.getUsername(), entry.getText()});
        return table(rows);
    }
    private JScrollPane schedule(AppointmentService appointments) {
        DefaultTableModel rows = readOnly("Appointment", "Patient ID", "Start", "Duration", "Status");
        for (Appointment a : appointments.forDoctor(user.getDoctorId())) {
            rows.addRow(new Object[]{a.getId(), a.getPatientId(), a.getStartTime(), a.getDuration(), a.getStatus()});
        }
        return table(rows);
    }
}
