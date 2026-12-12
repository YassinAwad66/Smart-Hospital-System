package gui;

import model.Appointment;
import model.Doctor;
import exceptions.HospitalException;
import model.Patient;
import service.AppointmentService;
import service.DataListener;
import service.PatientService;
import validation.Validator;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.function.Function;

/** Patients screen: searchable table, quick-view card, add/edit dialog and full profile dialog. */
public class PatientsPanel extends JPanel implements DataListener {
    private static final DateTimeFormatter DAY_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DateTimeFormatter HOUR = DateTimeFormatter.ofPattern("HH:mm");

    private final PatientService patients;
    private final AppointmentService appointments;

    // Members 3 and 4 plug their data in here (patient id -> lines of text).
    private Function<String, List<String>> historyProvider = id -> List.of();
    private Function<String, List<String>> invoiceProvider = id -> List.of();

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"ID", "Name", "Phone", "Age", "Last visit", "Status"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
        @Override public Class<?> getColumnClass(int column) { return column == 3 ? Integer.class : String.class; }
    };
    private final JTable table = new JTable(tableModel);
    private final JTextField searchField = new JTextField();
    private final JLabel countLabel = styledLabel(" ", 13, false, UIKit.SECONDARY_TEXT);
    private final JPanel quickView = styledCard();
    private String statusFilter = "All";

    public PatientsPanel(PatientService patients, AppointmentService appointments) {
        this.patients = patients;
        this.appointments = appointments;
        appointments.addListener(this);   // "last visit" changes when an appointment is completed

        setLayout(new BorderLayout(0, 14));
        UIKit.stylePanel(this);
        setBorder(new EmptyBorder(20, 24, 20, 24));
        add(buildTop(), BorderLayout.NORTH);
        add(buildTableCard(), BorderLayout.CENTER);

        quickView.setPreferredSize(new Dimension(290, 0));
        add(quickView, BorderLayout.EAST);

        reload();
    }

    public void setHistoryProvider(Function<String, List<String>> provider) { this.historyProvider = provider; }
    public void setInvoiceProvider(Function<String, List<String>> provider) { this.invoiceProvider = provider; }

    @Override
    public void onDataChanged() {
        SwingUtilities.invokeLater(this::reload);
    }

    // layout
    private JComponent buildTop() {
        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);

        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);
        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        titles.add(styledLabel("Patients", 26, true, UIKit.TEXT_COLOR));
        titles.add(countLabel);
        titleRow.add(titles, BorderLayout.WEST);
        JButton add = styledButton("+  New patient", true);
        add.addActionListener(e -> openForm(null));
        JPanel addBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 8));
        addBox.setOpaque(false);
        addBox.add(add);
        titleRow.add(addBox, BorderLayout.EAST);

        JPanel tools = new JPanel(new BorderLayout(14, 0));
        tools.setOpaque(false);
        UIKit.styleTextField(searchField);
        searchField.setToolTipText("Search by ID, name or phone");
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { reload(); }
            public void removeUpdate(DocumentEvent e) { reload(); }
            public void changedUpdate(DocumentEvent e) { reload(); }
        });
        JPanel searchBox = new JPanel(new BorderLayout(8, 0));
        searchBox.setOpaque(false);
        searchBox.add(styledLabel("Search", 13, true, UIKit.SECONDARY_TEXT), BorderLayout.WEST);
        searchBox.add(searchField, BorderLayout.CENTER);
        tools.add(searchBox, BorderLayout.CENTER);

        JPanel chips = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        chips.setOpaque(false);
        List<JButton> chipButtons = new java.util.ArrayList<>();
        for (String name : new String[]{"All", "Active", "Inactive"}) {
            JButton chip = styledButton(name, false);
            chip.addActionListener(e -> {
                statusFilter = name;
                for (JButton other : chipButtons) setChosen(other, other == chip);
                reload();
            });
            setChosen(chip, name.equals(statusFilter));
            chipButtons.add(chip);
            chips.add(chip);
        }
        tools.add(chips, BorderLayout.EAST);

        top.add(titleRow, BorderLayout.NORTH);
        top.add(tools, BorderLayout.CENTER);
        return top;
    }

    private JComponent buildTableCard() {
        UIKit.styleTable(table);
        table.setAutoCreateRowSorter(true);                    // click a column title to sort
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        javax.swing.table.DefaultTableCellRenderer centre = new javax.swing.table.DefaultTableCellRenderer();
        centre.setHorizontalAlignment(SwingConstants.CENTER);
        table.getColumnModel().getColumn(3).setCellRenderer(centre);
        table.getColumnModel().getColumn(4).setCellRenderer(centre);
        table.getColumnModel().getColumn(0).setMaxWidth(90);
        table.getColumnModel().getColumn(3).setMaxWidth(60);
        table.getColumnModel().getColumn(5).setMaxWidth(90);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) refreshQuickView();
        });
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && selected() != null) openProfile(selected());
            }
        });
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UIKit.BORDER_COLOR));
        scroll.getViewport().setBackground(UIKit.SURFACE_COLOR);

        JPanel wrap = new JPanel(new BorderLayout(0, 6));
        wrap.setOpaque(false);
        wrap.setBorder(new EmptyBorder(0, 0, 0, 14));
        wrap.add(scroll, BorderLayout.CENTER);
        wrap.add(styledLabel("Click a column title to sort. Double-click a row to open the profile.",
                12, false, UIKit.SECONDARY_TEXT), BorderLayout.SOUTH);
        return wrap;
    }

    // data
    public void reload() {
        String keep = selectedId();
        tableModel.setRowCount(0);
        for (Patient p : patients.search(searchField.getText())) {
            if (statusFilter.equals("Active") && !p.isActive()) continue;
            if (statusFilter.equals("Inactive") && p.isActive()) continue;
            LocalDate last = appointments.lastVisit(p.getId());
            tableModel.addRow(new Object[]{p.getId(), p.getName(), p.getPhone(), p.getAge(),
                    last == null ? "-" : last.toString(), p.isActive() ? "Active" : "Inactive"});
        }
        int total = patients.search("").size();
        countLabel.setText(tableModel.getRowCount() + " shown of " + total + " patients");
        if (keep != null) {
            for (int row = 0; row < table.getRowCount(); row++) {
                if (keep.equals(table.getValueAt(row, 0))) {
                    table.setRowSelectionInterval(row, row);
                    break;
                }
            }
        }
        refreshQuickView();
    }

    private String selectedId() {
        int row = table.getSelectedRow();
        return row < 0 ? null : (String) table.getValueAt(row, 0);
    }

    private Patient selected() {
        String id = selectedId();
        return id == null ? null : patients.findById(id);
    }

    // ------------------------------------------------------------------ quick view
    private void refreshQuickView() {
        quickView.removeAll();
        quickView.setLayout(new BorderLayout());
        Patient p = selected();
        if (p == null) {
            JLabel hint = styledLabel("<html><center>Select a patient<br>to see a summary</center></html>",
                    14, false, UIKit.SECONDARY_TEXT);
            hint.setHorizontalAlignment(SwingConstants.CENTER);
            quickView.add(hint, BorderLayout.CENTER);
        } else {
            JPanel body = new JPanel();
            body.setOpaque(false);
            body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
            body.add(avatar(p.getName()));
            body.add(Box.createVerticalStrut(10));
            body.add(centered(styledLabel(p.getName(), 18, true, UIKit.TEXT_COLOR)));
            body.add(centered(styledLabel(p.getId() + "  |  " + (p.isActive() ? "Active" : "Inactive"),
                    12, false, p.isActive() ? UIKit.ACCENT_COLOR : UIKit.ERROR_COLOR)));
            body.add(Box.createVerticalStrut(14));
            body.add(line("Phone", p.getPhone()));
            body.add(line("Age", p.getAge() + " years"));
            body.add(line("Address", p.getAddress().isEmpty() ? "-" : p.getAddress()));
            body.add(line("Emergency", p.getEmergencyContact().isEmpty() ? "-" : p.getEmergencyContact()));
            LocalDate last = appointments.lastVisit(p.getId());
            body.add(line("Last visit", last == null ? "-" : last.format(DAY_TIME)));
            body.add(Box.createVerticalStrut(8));
            JLabel allergy = styledLabel(p.getAllergies().isEmpty() ? "No known allergies"
                    : "Allergies: " + p.getAllergies(), 12, true,
                    p.getAllergies().isEmpty() ? UIKit.SECONDARY_TEXT : UIKit.ERROR_COLOR);
            allergy.setAlignmentX(Component.LEFT_ALIGNMENT);
            body.add(allergy);
            quickView.add(body, BorderLayout.NORTH);

            JPanel buttons = new JPanel(new GridLayout(2, 1, 0, 8));
            buttons.setOpaque(false);
            JButton profile = styledButton("Open profile", true);
            profile.addActionListener(e -> openProfile(p));
            JButton edit = styledButton("Edit details", false);
            edit.addActionListener(e -> openForm(p));
            buttons.add(profile);
            buttons.add(edit);
            quickView.add(buttons, BorderLayout.SOUTH);
        }
        quickView.revalidate();
        quickView.repaint();
    }

    private static JComponent centered(JComponent c) {
        if (c instanceof JLabel label) label.setHorizontalAlignment(SwingConstants.CENTER);
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        return c;
    }

    private JComponent avatar(String name) {
        String[] words = name.trim().split("\\s+");
        String initials = ("" + words[0].charAt(0) + (words.length > 1 ? words[1].charAt(0) : "")).toUpperCase();
        JComponent c = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                int d = 64, x = (getWidth() - d) / 2;
                g2.setColor(new Color(219, 234, 254));
                g2.fillOval(x, 0, d, d);
                g2.setColor(UIKit.ACCENT_COLOR);
                g2.setFont(new Font(UIKit.BODY_FONT.getName(), Font.BOLD, 22));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(initials, x + (d - fm.stringWidth(initials)) / 2, (d + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
        };
        c.setPreferredSize(new Dimension(64, 64));
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    private JComponent line(String title, String value) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(4, 0, 4, 0));
        JLabel t = styledLabel(title, 12, false, UIKit.SECONDARY_TEXT);
        t.setPreferredSize(new Dimension(80, 18));
        row.add(t, BorderLayout.WEST);
        row.add(styledLabel("<html>" + value + "</html>", 13, false, UIKit.TEXT_COLOR), BorderLayout.CENTER);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        return row;
    }

    // add / edit dialog
    private void openForm(Patient existing) {
        boolean isNew = existing == null;
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                isNew ? "New patient" : "Edit patient", Dialog.ModalityType.APPLICATION_MODAL);

        JTextField name = new JTextField(isNew ? "" : existing.getName(), 22);
        JTextField phone = new JTextField(isNew ? "" : existing.getPhone());
        JTextField birth = new JTextField(isNew ? "" : existing.getBirthDate().toString());
        JTextField address = new JTextField(isNew ? "" : existing.getAddress());
        JTextField emergency = new JTextField(isNew ? "" : existing.getEmergencyContact());
        JTextField allergies = new JTextField(isNew ? "" : existing.getAllergies());
        JCheckBox active = new JCheckBox("Active patient", isNew || existing.isActive());
        active.setOpaque(false);
        active.setForeground(UIKit.TEXT_COLOR);
        active.setFont(UIKit.BODY_FONT);
        JLabel error = styledLabel(" ", 12, true, UIKit.ERROR_COLOR);

        JPanel form = new JPanel(new GridBagLayout());
        UIKit.stylePanel(form);
        form.setBorder(new EmptyBorder(18, 22, 8, 22));
        String[] labels = {"Full name *", "Phone (11 digits) *", "Birth date (yyyy-mm-dd) *", "Address",
                "Emergency contact (11 digits)", "Allergies"};
        JTextField[] fields = {name, phone, birth, address, emergency, allergies};
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(4, 0, 4, 0);
        for (int i = 0; i < fields.length; i++) {
            g.gridx = 0; g.gridy = i * 2; g.weightx = 1;
            form.add(styledLabel(labels[i], 12, true, UIKit.SECONDARY_TEXT), g);
            g.gridy = i * 2 + 1;
            UIKit.styleTextField(fields[i]);
            form.add(fields[i], g);
        }
        if (!isNew) {
            g.gridy = fields.length * 2;
            form.add(active, g);
        }

        JButton save = styledButton(isNew ? "Register" : "Save changes", true);
        JButton cancel = styledButton("Cancel", false);
        cancel.addActionListener(e -> dialog.dispose());
        save.addActionListener(e -> {
            // 1) field checks with the shared Validator
            LocalDate birthDate = null;
            String birthError = null;
            try {
                birthDate = LocalDate.parse(birth.getText().trim());
            } catch (DateTimeParseException ex) {
                birthError = birth.getText().isBlank() ? "Birth date is required."
                        : "Birth date must look like 1990-05-31.";
            }
            String emergencyText = emergency.getText().trim();
            String emergencyError = emergencyText.isEmpty() || Validator.phone(emergencyText) == null
                    ? null : "Emergency contact must be exactly 11 digits.";
            String problem = Validator.firstError(
                    Validator.name(name.getText(), "Name"),
                    Validator.phone(phone.getText()),
                    birthError != null ? birthError : Validator.birthDate(birthDate),
                    emergencyError);
            if (problem != null) {
                error.setText(problem);
                return;
            }
            // 2) patient rules (duplicates, ...) live in the service
            try {
                String refused = isNew
                        ? patients.register(name.getText(), phone.getText(), address.getText(), birthDate,
                                emergencyText, allergies.getText())
                        : patients.update(existing.getId(), name.getText(), phone.getText(), address.getText(),
                                birthDate, emergencyText, allergies.getText(), active.isSelected());
                if (refused != null) {
                    error.setText(refused);
                    return;
                }
                dialog.dispose();
                reload();
            } catch (HospitalException ex) {
                error.setText(ex.getMessage());
            }
        });

        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.setBackground(UIKit.BACKGROUND_COLOR);
        bottom.setBorder(new EmptyBorder(4, 22, 16, 22));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(cancel);
        buttons.add(save);
        bottom.add(error, BorderLayout.NORTH);
        bottom.add(buttons, BorderLayout.SOUTH);

        dialog.add(styledLabel("  " + (isNew ? "Register a new patient" : "Edit " + existing.getName()),
                18, true, UIKit.TEXT_COLOR), BorderLayout.NORTH);
        ((JComponent) dialog.getContentPane()).setBackground(UIKit.BACKGROUND_COLOR);
        ((JLabel) dialog.getContentPane().getComponent(0)).setBorder(new EmptyBorder(16, 22, 0, 22));
        dialog.add(form, BorderLayout.CENTER);
        dialog.add(bottom, BorderLayout.SOUTH);
        dialog.getRootPane().setDefaultButton(save);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(420, 0));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    // profile dialog (view only)
    private void openProfile(Patient p) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Patient profile", Dialog.ModalityType.APPLICATION_MODAL);

        JPanel head = new JPanel(new BorderLayout(14, 0));
        head.setBackground(UIKit.ACCENT_COLOR);
        head.setBorder(new EmptyBorder(16, 22, 16, 22));
        JPanel names = new JPanel(new GridLayout(2, 1));
        names.setOpaque(false);
        names.add(styledLabel(p.getName(), 20, true, Color.WHITE));
        names.add(styledLabel(p.getId() + "  |  " + p.getAge() + " years  |  " + p.getPhone(),
                13, false, new Color(0xD9F2EE)));
        head.add(names, BorderLayout.CENTER);
        if (!p.getAllergies().isEmpty()) {
            JLabel warn = styledLabel("  Allergies: " + p.getAllergies() + "  ", 12, true, UIKit.ERROR_COLOR);
            warn.setOpaque(true);
            warn.setBackground(UIKit.SURFACE_COLOR);
            head.add(warn, BorderLayout.EAST);
        }

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font(UIKit.BODY_FONT.getName(), Font.BOLD, 13));
        tabs.setBackground(UIKit.SURFACE_COLOR);
        tabs.setForeground(UIKit.TEXT_COLOR);
        tabs.addTab("Details", detailsTab(p));
        tabs.addTab("Appointments", appointmentsTab(p));
        tabs.addTab("Medical history", listTab(historyProvider.apply(p.getId()),
                "No consultations recorded yet."));
        tabs.addTab("Invoices", listTab(invoiceProvider.apply(p.getId()), "No invoices yet."));

        JButton close = styledButton("Close", false);
        close.addActionListener(e -> dialog.dispose());
        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        foot.setBackground(UIKit.BACKGROUND_COLOR);
        foot.add(close);

        dialog.add(head, BorderLayout.NORTH);
        dialog.add(tabs, BorderLayout.CENTER);
        dialog.add(foot, BorderLayout.SOUTH);
        dialog.setSize(640, 460);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private JComponent detailsTab(Patient p) {
        JPanel box = new JPanel();
        UIKit.stylePanel(box);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setBorder(new EmptyBorder(16, 22, 16, 22));
        box.add(line("Birth date", p.getBirthDate().format(DAY_TIME)));
        box.add(line("Address", p.getAddress().isEmpty() ? "-" : p.getAddress()));
        box.add(line("Emergency", p.getEmergencyContact().isEmpty() ? "-" : p.getEmergencyContact()));
        box.add(line("Allergies", p.getAllergies().isEmpty() ? "None recorded" : p.getAllergies()));
        box.add(line("Status", p.isActive() ? "Active" : "Inactive"));
        LocalDate last = appointments.lastVisit(p.getId());
        box.add(line("Last visit", last == null ? "-" : last.format(DAY_TIME)));
        return box;
    }

    private JComponent appointmentsTab(Patient p) {
        DefaultTableModel m = new DefaultTableModel(new Object[]{"Date", "Time", "Doctor", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        for (Appointment a : appointments.forPatient(p.getId())) {
            Doctor d = appointments.findDoctor(a.getDoctorId());
            m.addRow(new Object[]{a.getStartTime().toLocalDate().format(DAY_TIME),
                    a.getStartTime().toLocalTime().format(HOUR), d == null ? a.getDoctorId() : d.getName(), a.getStatus()});
        }
        JTable t = new JTable(m);
        UIKit.styleTable(t);
        JScrollPane scroll = new JScrollPane(t);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UIKit.SURFACE_COLOR);
        if (m.getRowCount() == 0) return listTab(List.of(), "No appointments yet.");
        return scroll;
    }

    private JComponent listTab(List<String> lines, String emptyText) {
        JPanel box = new JPanel(new BorderLayout());
        UIKit.stylePanel(box);
        if (lines.isEmpty()) {
            JLabel l = styledLabel(emptyText, 14, false, UIKit.SECONDARY_TEXT);
            l.setHorizontalAlignment(SwingConstants.CENTER);
            box.add(l, BorderLayout.CENTER);
        } else {
            JList<String> list = new JList<>(lines.toArray(new String[0]));
            list.setFont(new Font(UIKit.BODY_FONT.getName(), Font.PLAIN, 13));
            list.setForeground(UIKit.TEXT_COLOR);
            list.setBackground(UIKit.SURFACE_COLOR);
            list.setFixedCellHeight(30);
            box.add(new JScrollPane(list), BorderLayout.CENTER);
        }
        return box;
    }

    private static JLabel styledLabel(String text, int size, boolean bold, Color color) {
        JLabel label = new JLabel(text);
        if (size >= 24) {
            UIKit.styleTitle(label);
        } else if (size >= 18) {
            UIKit.styleHeading(label);
        } else if (UIKit.SECONDARY_TEXT.equals(color)) {
            UIKit.styleSecondaryLabel(label);
        } else {
            UIKit.styleLabel(label);
        }
        label.setFont(new Font(UIKit.BODY_FONT.getName(), bold ? Font.BOLD : Font.PLAIN, size));
        label.setForeground(color);
        return label;
    }

    private static JButton styledButton(String text, boolean primary) {
        JButton button = new JButton(text);
        if (primary) {
            UIKit.stylePrimaryButton(button);
        } else {
            UIKit.styleSecondaryButton(button);
        }
        return button;
    }

    private static JPanel styledCard() {
        JPanel card = new JPanel();
        UIKit.styleCard(card);
        return card;
    }

    private static void setChosen(JButton button, boolean chosen) {
        button.setBackground(chosen ? UIKit.PRIMARY_COLOR : UIKit.SURFACE_COLOR);
        button.setForeground(UIKit.TEXT_COLOR);
    }
}
