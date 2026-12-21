package gui;

import exceptions.HospitalException;
import model.*;
import service.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class MainFrame extends JFrame {
    private static final DateTimeFormatter CLOCK_FORMAT = DateTimeFormatter.ofPattern("EEE, dd MMM  •  HH:mm");
    private static final DateTimeFormatter TABLE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final AdminService admin;
    private final User user;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JPanel sidebar = UIKit.createSidebar();
    private final JLabel heading = new JLabel();
    private final JLabel breadcrumb = new JLabel();
    private final JLabel clockLabel = new JLabel();
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private final Timer clockTimer;
    private String activeScreen;
    private boolean first = true;

    public MainFrame(AdminService admin, AppointmentService appointments, PatientService patients,
                     QueueService queue, ConsultationService consultations, PharmacyService pharmacy,
                     BillingService billing, DashboardService dashboard, ReportService reports,
                     Runnable afterLogout) {
        this.admin = admin;
        this.user = admin.getCurrentUser();
        if (user == null) throw new HospitalException("Please log in first.");
        String hospitalName = admin.loadSettings().getProperty("hospitalName", "Smart Hospital");
        setTitle(hospitalName);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1340, 840);
        setMinimumSize(new Dimension(1020, 660));
        setLocationRelativeTo(null);

        content.setOpaque(true);
        content.setBackground(UIKit.BACKGROUND_COLOR);

        // Sidebar branding header
        JPanel brand = new JPanel(new BorderLayout(10, 0));
        brand.setOpaque(false);
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        brand.add(UIKit.createIconBadge(UIKit.Glyph.CROSS, Color.WHITE, UIKit.PRIMARY_COLOR, 38), BorderLayout.WEST);

        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel brandName = new JLabel(hospitalName);
        brandName.setFont(UIKit.font(15, true));
        brandName.setForeground(Color.WHITE);
        JLabel brandSub = new JLabel("Care Portal");
        brandSub.setFont(UIKit.font(11, false));
        brandSub.setForeground(UIKit.SECONDARY_TEXT);
        brandText.add(brandName);
        brandText.add(brandSub);
        brand.add(brandText, BorderLayout.CENTER);
        sidebar.add(brand);
        sidebar.add(Box.createVerticalStrut(20));

        // Navigation section label
        JLabel navLabel = new JLabel("WORKSPACE");
        navLabel.setFont(UIKit.font(10, true));
        navLabel.setForeground(UIKit.MUTED_TEXT);
        navLabel.setBorder(new EmptyBorder(0, 12, 6, 0));
        navLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(navLabel);

        addScreen("Dashboard", UIKit.Glyph.DASHBOARD, () -> new DashboardPanel(dashboard));
        addScreen("Users", UIKit.Glyph.USERS, () -> new UsersPanel(admin));
        addScreen("Doctors", UIKit.Glyph.DOCTORS, () -> new DoctorsPanel(admin));
        if (user.getRole() == Role.ADMIN) {
            addScreen("Patients", UIKit.Glyph.PATIENTS, () -> AdminReviewPanel.patients(patients));
            addScreen("Appointments", UIKit.Glyph.APPOINTMENTS,
                    () -> AdminReviewPanel.appointments("Appointments", admin.getDoctors(), appointments));
            addScreen("Queue", UIKit.Glyph.QUEUE, () -> AdminReviewPanel.queue(queue));
            addScreen("Schedule", UIKit.Glyph.SCHEDULE,
                    () -> AdminReviewPanel.appointments("Doctor schedule", admin.getDoctors(), appointments));
            addScreen("Consultation", UIKit.Glyph.CONSULTATION,
                    () -> AdminReviewPanel.consultations(admin.getDoctors(), patients, consultations));
            addScreen("Pharmacy", UIKit.Glyph.PHARMACY, () -> AdminReviewPanel.pharmacy(pharmacy));
            addScreen("Billing", UIKit.Glyph.BILLING, () -> AdminReviewPanel.billing(billing));
        } else {
            addScreen("Patients", UIKit.Glyph.PATIENTS, () -> new PatientsPanel(patients, appointments));
            addScreen("Appointments", UIKit.Glyph.APPOINTMENTS, () -> new AppointmentsPanel(appointments, patients));
           addScreen("Queue", UIKit.Glyph.QUEUE,
        () -> new QueuePanel(queue, appointments, patients, admin.getActiveDoctors()
                .stream()
                .filter(d -> user.getRole() != Role.DOCTOR
                        || d.getId().equals(user.getDoctorId()))
                .toList()));
            addScreen("Schedule", UIKit.Glyph.SCHEDULE, () -> schedule(appointments));
            addScreen("Consultation", UIKit.Glyph.CONSULTATION, () -> new ConsultationPanel(
                    consultations, appointments, patients, pharmacy, queue, user.getDoctorId()));
            addScreen("Pharmacy", UIKit.Glyph.PHARMACY, () -> new PharmacyPanel(pharmacy));
            addScreen("Billing", UIKit.Glyph.BILLING, () -> new BillingPanel(billing));
        }
        addScreen("Reports", UIKit.Glyph.REPORTS, () -> new ReportsPanel(reports));
        addScreen("Activity", UIKit.Glyph.ACTIVITY, this::activity);

        sidebar.add(Box.createVerticalGlue());

        // User profile card at bottom of sidebar
        sidebar.add(buildUserCard());
        sidebar.add(Box.createVerticalStrut(10));

        JButton logout = new JButton("Sign out");
        UIKit.styleDangerButton(logout);
        logout.setIcon(UIKit.createGlyphIcon(UIKit.Glyph.LOGOUT, Color.WHITE, 16));
        logout.setIconTextGap(8);
        logout.setAlignmentX(Component.LEFT_ALIGNMENT);
        logout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        logout.addActionListener(e -> {
            if (!UIKit.showConfirm(this, "Sign out of " + hospitalName + "?")) return;
            admin.logout();
            dispose();
            afterLogout.run();
        });
        sidebar.add(logout);

        // Compact modern top header bar
        JPanel top = new JPanel(new BorderLayout(16, 0)) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.setColor(UIKit.HEADER_BG);
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(UIKit.BORDER_COLOR);
                g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            }
        };
        top.setPreferredSize(new Dimension(0, 58));
        top.setBorder(new EmptyBorder(0, 22, 0, 22));

        JPanel leftHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftHeader.setOpaque(false);
        breadcrumb.setFont(UIKit.font(12, false));
        breadcrumb.setForeground(UIKit.MUTED_TEXT);
        breadcrumb.setText(hospitalName + "  /");
        heading.setFont(UIKit.font(17, true));
        heading.setForeground(UIKit.TEXT_COLOR);
        leftHeader.add(breadcrumb);
        leftHeader.add(heading);

        JPanel leftWrap = new JPanel(new GridBagLayout());
        leftWrap.setOpaque(false);
        leftWrap.add(leftHeader);

        JPanel rightHeader = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        rightHeader.setOpaque(false);
        clockLabel.setFont(UIKit.font(12, false));
        clockLabel.setForeground(UIKit.SECONDARY_TEXT);
        clockLabel.setIcon(UIKit.createGlyphIcon(UIKit.Glyph.CLOCK, UIKit.SECONDARY_TEXT, 14));
        clockLabel.setIconTextGap(6);
        updateClock();
        rightHeader.add(clockLabel);
        rightHeader.add(UIKit.createBadge(user.getRole().name(), roleColor(user.getRole()),
                UIKit.withAlpha(roleColor(user.getRole()), 36)));

        JPanel rightWrap = new JPanel(new GridBagLayout());
        rightWrap.setOpaque(false);
        rightWrap.add(rightHeader);

        top.add(leftWrap, BorderLayout.WEST);
        top.add(rightWrap, BorderLayout.EAST);

        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(UIKit.BACKGROUND_COLOR);
        main.add(top, BorderLayout.NORTH);
        main.add(content, BorderLayout.CENTER);

        JScrollPane sidebarScroll = new JScrollPane(sidebar,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sidebarScroll.setBorder(null);
        sidebarScroll.setPreferredSize(new Dimension(248, 0));
        sidebarScroll.getVerticalScrollBar().setUnitIncrement(18);
        add(sidebarScroll, BorderLayout.WEST);
        add(main, BorderLayout.CENTER);

        clockTimer = new Timer(15_000, e -> updateClock());
        clockTimer.start();
    }

    @Override
    public void dispose() {
        if (clockTimer != null) clockTimer.stop();
        super.dispose();
    }

    private void updateClock() {
        clockLabel.setText(LocalDateTime.now().format(CLOCK_FORMAT));
    }

    private JPanel buildUserCard() {
        JPanel card = new JPanel(new BorderLayout(10, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0x162236));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.setColor(UIKit.BORDER_COLOR);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(10, 10, 10, 10));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));

        String initial = user.getUsername().isBlank() ? "U"
                : user.getUsername().substring(0, 1).toUpperCase();
        JComponent avatar = new JComponent() {
            @Override public Dimension getPreferredSize() { return new Dimension(36, 36); }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color rc = roleColor(user.getRole());
                g2.setPaint(new GradientPaint(0, 0, rc.darker(), 36, 36, rc));
                g2.fillOval(0, 0, 35, 35);
                g2.setColor(Color.WHITE);
                g2.setFont(UIKit.font(14, true));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(initial, (36 - fm.stringWidth(initial)) / 2,
                        (36 + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
        };

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        JLabel name = new JLabel(user.getUsername());
        name.setFont(UIKit.font(13, true));
        name.setForeground(UIKit.TEXT_COLOR);
        JLabel role = new JLabel(formatRole(user.getRole()));
        role.setFont(UIKit.font(11, false));
        role.setForeground(UIKit.SECONDARY_TEXT);
        info.add(name);
        info.add(role);

        card.add(avatar, BorderLayout.WEST);
        card.add(info, BorderLayout.CENTER);
        return card;
    }

    private static Color roleColor(Role role) {
        return switch (role) {
            case ADMIN -> UIKit.ACCENT_COLOR;
            case DOCTOR -> UIKit.VIOLET_COLOR;
            case RECEPTIONIST -> UIKit.SUCCESS_COLOR;
            case PHARMACIST -> UIKit.WARNING_COLOR;
            case ACCOUNTANT -> UIKit.INFO_COLOR;
        };
    }

    private static String formatRole(Role role) {
        String s = role.name().toLowerCase();
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private void addScreen(String name, UIKit.Glyph glyph, Supplier<JComponent> factory) {
        if (!user.getRole().canOpen(name)) return;
        JButton button = new JButton(name);
        button.setIcon(UIKit.createGlyphIcon(glyph, UIKit.SECONDARY_TEXT, 17));
        UIKit.styleNavigationButton(button, false);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        navButtons.put(name, button);
        sidebar.add(button);
        sidebar.add(Box.createVerticalStrut(4));

        // Create each screen only when opened. Keep it for this session.
        final JComponent[] panel = {null};
        Runnable open = () -> {
            try {
                if (panel[0] == null || panel[0] instanceof AdminReviewPanel
                        || name.equals("Schedule") || name.equals("Activity")) {
                    if (panel[0] != null) content.remove(panel[0]);
                    panel[0] = factory.get();
                    content.add(panel[0], name);
                }
                if (panel[0] instanceof UsersPanel users) users.refresh();
                if (panel[0] instanceof DoctorsPanel doctors) doctors.refresh();
                if (panel[0] instanceof AppointmentsPanel appointmentPanel) appointmentPanel.refresh();
                activeScreen = name;
                updateNavHighlight();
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

    private void updateNavHighlight() {
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean active = entry.getKey().equals(activeScreen);
            JButton btn = entry.getValue();
            UIKit.styleNavigationButton(btn, active);
            UIKit.Glyph glyph = glyphFor(entry.getKey());
            btn.setIcon(UIKit.createGlyphIcon(glyph, active ? UIKit.ACCENT_COLOR : UIKit.SECONDARY_TEXT, 17));
        }
    }

    private static UIKit.Glyph glyphFor(String name) {
        return switch (name) {
            case "Dashboard" -> UIKit.Glyph.DASHBOARD;
            case "Users" -> UIKit.Glyph.USERS;
            case "Doctors" -> UIKit.Glyph.DOCTORS;
            case "Patients" -> UIKit.Glyph.PATIENTS;
            case "Appointments" -> UIKit.Glyph.APPOINTMENTS;
            case "Queue" -> UIKit.Glyph.QUEUE;
            case "Schedule" -> UIKit.Glyph.SCHEDULE;
            case "Consultation" -> UIKit.Glyph.CONSULTATION;
            case "Pharmacy" -> UIKit.Glyph.PHARMACY;
            case "Billing" -> UIKit.Glyph.BILLING;
            case "Reports" -> UIKit.Glyph.REPORTS;
            case "Activity" -> UIKit.Glyph.ACTIVITY;
            default -> UIKit.Glyph.DASHBOARD;
        };
    }

    private DefaultTableModel readOnly(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    private JPanel tablePage(String title, String subtitle, DefaultTableModel model, int badgeColumn) {
        JPanel page = UIKit.createGradientPanel();
        page.setLayout(new BorderLayout(0, 14));
        page.setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel t = new JLabel(title);
        UIKit.styleTitle(t);
        JLabel sub = new JLabel(subtitle);
        UIKit.styleSecondaryLabel(sub);
        titles.add(t);
        titles.add(Box.createVerticalStrut(3));
        titles.add(sub);
        head.add(titles, BorderLayout.WEST);
        head.add(UIKit.createBadge(model.getRowCount() + " records", UIKit.ACCENT_COLOR,
                UIKit.withAlpha(UIKit.ACCENT_COLOR, 34)), BorderLayout.EAST);

        JTable table = new JTable(model);
        UIKit.styleTable(table);
        table.setAutoCreateRowSorter(true);
        if (badgeColumn >= 0 && badgeColumn < table.getColumnCount()) {
            table.getColumnModel().getColumn(badgeColumn).setCellRenderer(UIKit.createStatusBadgeRenderer());
        }
        JScrollPane scroll = new JScrollPane(table);
        UIKit.styleScrollPane(scroll);

        JPanel card = UIKit.createCard(new BorderLayout());
        card.setBorder(new EmptyBorder(4, 4, 4, 4));
        card.add(scroll, BorderLayout.CENTER);

        page.add(head, BorderLayout.NORTH);
        page.add(card, BorderLayout.CENTER);
        return page;
    }

    private JComponent activity() {
        DefaultTableModel rows = readOnly("Time", "Username", "Activity");
        List<ActivityEntry> entries = new ArrayList<>(admin.getActivity());
        entries.sort(Comparator.comparing(ActivityEntry::getTime).reversed());
        for (ActivityEntry entry : entries) {
            rows.addRow(new Object[]{entry.getTime().format(TABLE_TIME), entry.getUsername(), entry.getText()});
        }
        return tablePage("Activity Log", "Recent system actions ordered from newest to oldest.", rows, -1);
    }

    private JComponent schedule(AppointmentService appointments) {
        DefaultTableModel rows = readOnly("Appointment", "Patient ID", "Start", "Duration (min)", "Status");
        for (Appointment a : appointments.forDoctor(user.getDoctorId())) {
            rows.addRow(new Object[]{a.getId(), a.getPatientId(), a.getStartTime().format(TABLE_TIME),
                    a.getDuration(), a.getStatus()});
        }
        return tablePage("My Schedule", "Your upcoming and past patient appointments.", rows, 4);
    }
}
