package gui;

import exceptions.HospitalException;
import model.Appointment;
import model.Doctor;
import model.Patient;
import service.AppointmentService;
import service.DataListener;
import service.PatientService;
import validation.Validator;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Patients screen: searchable table, quick-view card, add/edit dialog and full profile dialog. */
public class PatientsPanel extends JPanel implements DataListener {
    private static final DateTimeFormatter DAY_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DateTimeFormatter HOUR = DateTimeFormatter.ofPattern("HH:mm");

    private final PatientService patients;
    private final AppointmentService appointments;

    private Function<String, List<String>> historyProvider = id -> List.of();
    private Function<String, List<String>> invoiceProvider = id -> List.of();

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"ID", "Name", "Phone", "Age", "Last visit", "Status"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
        @Override public Class<?> getColumnClass(int column) { return column == 3 ? Integer.class : String.class; }
    };
    private final JTable table = new JTable(tableModel);
    private final JTextField searchField = new JTextField();
    private final JLabel countBadge = UIKit.createBadge("0 patients", UIKit.ACCENT_COLOR,
            UIKit.withAlpha(UIKit.ACCENT_COLOR, 34));
    private final JPanel quickView = UIKit.createCard(new BorderLayout());
    private String statusFilter = "All";

    public PatientsPanel(PatientService patients, AppointmentService appointments) {
        this.patients = patients;
        this.appointments = appointments;
        appointments.addListener(this);

        setLayout(new BorderLayout(0, 14));
        UIKit.stylePanel(this);
        setBorder(new EmptyBorder(20, 22, 20, 22));
        add(buildTop(), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(14, 0));
        body.setOpaque(false);
        body.add(buildTableCard(), BorderLayout.CENTER);
        quickView.setPreferredSize(new Dimension(300, 0));
        body.add(quickView, BorderLayout.EAST);
        add(body, BorderLayout.CENTER);

        reload();
    }

    public void setHistoryProvider(Function<String, List<String>> provider) { this.historyProvider = provider; }
    public void setInvoiceProvider(Function<String, List<String>> provider) { this.invoiceProvider = provider; }

    @Override
    public void onDataChanged() {
        SwingUtilities.invokeLater(this::reload);
    }

    private JComponent buildTop() {
        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Patient Directory");
        UIKit.styleTitle(title);
        JLabel sub = new JLabel("Search patient records, view quick summaries, and manage profiles.");
        UIKit.styleSecondaryLabel(sub);
        titles.add(title);
        titles.add(Box.createVerticalStrut(3));
        titles.add(sub);

        JPanel rightTitle = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightTitle.setOpaque(false);
        rightTitle.add(countBadge);
        JButton add = new JButton("New patient");
        UIKit.stylePrimaryButton(add);
        add.setIcon(UIKit.createGlyphIcon(UIKit.Glyph.PLUS, Color.WHITE, 14));
        add.setIconTextGap(6);
        add.addActionListener(e -> openForm(null));
        rightTitle.add(add);

        JPanel titleRow = new JPanel(new BorderLayout(12, 0));
        titleRow.setOpaque(false);
        titleRow.add(titles, BorderLayout.WEST);
        JPanel rw = new JPanel(new GridBagLayout());
        rw.setOpaque(false);
        rw.add(rightTitle);
        titleRow.add(rw, BorderLayout.EAST);

        // Toolbar card
        JPanel tools = UIKit.createCard(new BorderLayout(14, 0));
        tools.setBorder(new EmptyBorder(10, 14, 10, 14));

        JPanel searchBox = UIKit.createSearchField(searchField, "Search by ID, name or phone");
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { reload(); }
            @Override public void removeUpdate(DocumentEvent e) { reload(); }
            @Override public void changedUpdate(DocumentEvent e) { reload(); }
        });
        tools.add(searchBox, BorderLayout.CENTER);

        JPanel chips = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        chips.setOpaque(false);
        List<JButton> chipButtons = new ArrayList<>();
        for (String name : new String[]{"All", "Active", "Inactive"}) {
            JButton chip = new JButton(name);
            chip.setBorder(new EmptyBorder(7, 14, 7, 14));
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
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        DefaultTableCellRenderer centre = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                super.getTableCellRendererComponent(t, v, sel, false, r, c);
                setHorizontalAlignment(SwingConstants.CENTER);
                int[] hover = (int[]) t.getClientProperty("UIKit.hoveredRow");
                setBackground(sel ? new Color(37, 99, 235, 165)
                        : hover != null && r == hover[0] ? UIKit.SURFACE_HOVER
                        : r % 2 == 0 ? UIKit.SURFACE_COLOR : new Color(0x1C2B42));
                setForeground(sel ? Color.WHITE : UIKit.TEXT_COLOR);
                setBorder(new EmptyBorder(0, 8, 0, 8));
                return this;
            }
        };
        table.getColumnModel().getColumn(3).setCellRenderer(centre);
        table.getColumnModel().getColumn(4).setCellRenderer(centre);
        table.getColumnModel().getColumn(5).setCellRenderer(UIKit.createStatusBadgeRenderer());
        table.getColumnModel().getColumn(0).setPreferredWidth(85);
        table.getColumnModel().getColumn(3).setMaxWidth(70);
        table.getColumnModel().getColumn(5).setPreferredWidth(105);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) refreshQuickView();
        });
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && selected() != null) openProfile(selected());
            }
        });
        JScrollPane scroll = new JScrollPane(table);
        UIKit.styleScrollPane(scroll);

        JPanel card = UIKit.createCard(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(6, 6, 10, 6));
        card.add(scroll, BorderLayout.CENTER);
        JLabel tip = new JLabel("  Tip: Click a column header to sort. Double-click a row to open the full profile.");
        UIKit.styleSecondaryLabel(tip);
        card.add(tip, BorderLayout.SOUTH);
        return card;
    }

    public void reload() {
        String keep = selectedId();
        tableModel.setRowCount(0);
        for (Patient p : patients.search(searchField.getText())) {
            if (statusFilter.equals("Active") && !p.isActive()) continue;
            if (statusFilter.equals("Inactive") && p.isActive()) continue;
            LocalDate last = appointments.lastVisit(p.getId());
            tableModel.addRow(new Object[]{p.getId(), p.getName(), p.getPhone(), p.getAge(),
                    last == null ? "—" : last.toString(), p.isActive() ? "Active" : "Inactive"});
        }
        int total = patients.search("").size();
        countBadge.setText(tableModel.getRowCount() + " of " + total + " patients");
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

    private void refreshQuickView() {
        quickView.removeAll();
        quickView.setLayout(new BorderLayout(0, 12));
        quickView.setBorder(new EmptyBorder(20, 18, 18, 18));
        Patient p = selected();
        if (p == null) {
            JPanel empty = new JPanel();
            empty.setOpaque(false);
            empty.setLayout(new BoxLayout(empty, BoxLayout.Y_AXIS));
            JComponent badge = UIKit.createIconBadge(UIKit.Glyph.PATIENTS, UIKit.SECONDARY_TEXT,
                    new Color(148, 163, 184, 24), 52);
            badge.setAlignmentX(Component.CENTER_ALIGNMENT);
            JLabel hint = UIKit.createEmptyState("No patient selected", "Click a row to preview their summary.");
            hint.setAlignmentX(Component.CENTER_ALIGNMENT);
            empty.add(Box.createVerticalGlue());
            empty.add(badge);
            empty.add(Box.createVerticalStrut(12));
            empty.add(hint);
            empty.add(Box.createVerticalGlue());
            quickView.add(empty, BorderLayout.CENTER);
        } else {
            JPanel body = new JPanel();
            body.setOpaque(false);
            body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
            body.add(avatar(p.getName()));
            body.add(Box.createVerticalStrut(12));

            JLabel nameLbl = new JLabel(p.getName(), SwingConstants.CENTER);
            nameLbl.setFont(UIKit.font(17, true));
            nameLbl.setForeground(UIKit.TEXT_COLOR);
            nameLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
            body.add(nameLbl);
            body.add(Box.createVerticalStrut(6));

            JPanel metaRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
            metaRow.setOpaque(false);
            metaRow.setAlignmentX(Component.CENTER_ALIGNMENT);
            JLabel idLbl = new JLabel(p.getId());
            idLbl.setFont(UIKit.font(12, false));
            idLbl.setForeground(UIKit.SECONDARY_TEXT);
            Color sc = p.isActive() ? UIKit.SUCCESS_COLOR : UIKit.ERROR_COLOR;
            metaRow.add(idLbl);
            metaRow.add(UIKit.createBadge(p.isActive() ? "Active" : "Inactive", sc, UIKit.withAlpha(sc, 38)));
            body.add(metaRow);

            body.add(Box.createVerticalStrut(14));
            JSeparator sep = new JSeparator();
            sep.setForeground(UIKit.BORDER_COLOR);
            sep.setBackground(UIKit.BORDER_COLOR);
            sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
            body.add(sep);
            body.add(Box.createVerticalStrut(10));

            body.add(line("Phone", p.getPhone()));
            body.add(line("Age", p.getAge() + " years"));
            body.add(line("Address", p.getAddress().isEmpty() ? "—" : p.getAddress()));
            body.add(line("Emergency", p.getEmergencyContact().isEmpty() ? "—" : p.getEmergencyContact()));
            LocalDate last = appointments.lastVisit(p.getId());
            body.add(line("Last visit", last == null ? "—" : last.format(DAY_TIME)));
            body.add(Box.createVerticalStrut(12));

            // Allergy alert box
            boolean hasAllergy = p.getAllergies() != null && !p.getAllergies().isBlank();
            JPanel allergyBox = new JPanel(new BorderLayout(8, 0));
            allergyBox.setOpaque(true);
            allergyBox.setBackground(hasAllergy ? new Color(239, 68, 68, 34) : new Color(16, 185, 129, 26));
            allergyBox.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(hasAllergy ? new Color(248, 113, 113, 100) : new Color(52, 211, 153, 80), 1, true),
                    new EmptyBorder(8, 10, 8, 10)));
            allergyBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
            allergyBox.setAlignmentX(Component.CENTER_ALIGNMENT);
            allergyBox.add(new JLabel(UIKit.createGlyphIcon(
                    hasAllergy ? UIKit.Glyph.ALERT : UIKit.Glyph.CHECK,
                    hasAllergy ? UIKit.ERROR_COLOR : UIKit.SUCCESS_COLOR, 15)), BorderLayout.WEST);
            JLabel allergyTxt = new JLabel("<html>" + (hasAllergy
                    ? "<b>Allergies:</b> " + UIKit.escapeHtml(p.getAllergies())
                    : "No known allergies") + "</html>");
            allergyTxt.setFont(UIKit.font(12, false));
            allergyTxt.setForeground(hasAllergy ? UIKit.ERROR_COLOR : UIKit.SUCCESS_COLOR);
            allergyBox.add(allergyTxt, BorderLayout.CENTER);
            body.add(allergyBox);

            quickView.add(body, BorderLayout.NORTH);

            JPanel buttons = new JPanel(new GridLayout(2, 1, 0, 8));
            buttons.setOpaque(false);
            JButton profile = new JButton("Open full profile");
            UIKit.stylePrimaryButton(profile);
            profile.addActionListener(e -> openProfile(p));
            JButton edit = new JButton("Edit details");
            UIKit.styleSecondaryButton(edit);
            edit.addActionListener(e -> openForm(p));
            buttons.add(profile);
            buttons.add(edit);
            quickView.add(buttons, BorderLayout.SOUTH);
        }
        quickView.revalidate();
        quickView.repaint();
    }

    private JComponent avatar(String name) {
        String trimmed = name == null ? "" : name.trim();
        String initials;
        if (trimmed.isEmpty()) {
            initials = "?";
        } else {
            String[] words = trimmed.split("\\s+");
            initials = ("" + words[0].charAt(0) + (words.length > 1 ? words[1].charAt(0) : "")).toUpperCase();
        }
        JComponent c = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
                int d = 68, x = (getWidth() - d) / 2;
                g2.setPaint(new GradientPaint(x, 0, UIKit.PRIMARY_COLOR, x + d, d, UIKit.ACCENT_COLOR));
                g2.fillOval(x, 0, d, d);
                g2.setColor(new Color(255, 255, 255, 65));
                g2.setStroke(new BasicStroke(2f));
                g2.drawOval(x + 1, 1, d - 2, d - 2);
                g2.setColor(Color.WHITE);
                g2.setFont(UIKit.font(24, true));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(initials, x + (d - fm.stringWidth(initials)) / 2,
                        (d + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
        };
        c.setPreferredSize(new Dimension(68, 68));
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));
        c.setAlignmentX(Component.CENTER_ALIGNMENT);
        return c;
    }

    private JComponent line(String title, String value) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(4, 2, 4, 2));
        JLabel t = new JLabel(title);
        t.setFont(UIKit.font(12, false));
        t.setForeground(UIKit.SECONDARY_TEXT);
        t.setPreferredSize(new Dimension(78, 18));
        JLabel v = new JLabel("<html>" + UIKit.escapeHtml(value) + "</html>");
        v.setFont(UIKit.font(13, false));
        v.setForeground(UIKit.TEXT_COLOR);
        row.add(t, BorderLayout.WEST);
        row.add(v, BorderLayout.CENTER);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        row.setAlignmentX(Component.CENTER_ALIGNMENT);
        return row;
    }

    private void openForm(Patient existing) {
        boolean isNew = existing == null;
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                isNew ? "New patient" : "Edit patient", Dialog.ModalityType.APPLICATION_MODAL);

        JTextField name = new JTextField(isNew ? "" : existing.getName(), 24);
        JTextField phone = new JTextField(isNew ? "" : existing.getPhone());
        JTextField birth = new JTextField(isNew ? "" : existing.getBirthDate().toString());
        JTextField address = new JTextField(isNew ? "" : existing.getAddress());
        JTextField emergency = new JTextField(isNew ? "" : existing.getEmergencyContact());
        JTextField allergies = new JTextField(isNew ? "" : existing.getAllergies());
        JCheckBox active = new JCheckBox("Active patient", isNew || existing.isActive());
        UIKit.styleCheckBox(active);

        JLabel error = new JLabel(" ");
        error.setFont(UIKit.font(12, true));
        error.setForeground(UIKit.ERROR_COLOR);

        JPanel root = UIKit.createGradientPanel();
        root.setLayout(new BorderLayout(0, 12));
        root.setBorder(new EmptyBorder(20, 24, 18, 24));

        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(isNew ? "Register New Patient" : "Edit " + existing.getName());
        title.setFont(UIKit.font(19, true));
        title.setForeground(UIKit.TEXT_COLOR);
        JLabel sub = new JLabel("Fields marked with * are required.");
        UIKit.styleSecondaryLabel(sub);
        head.add(title);
        head.add(Box.createVerticalStrut(3));
        head.add(sub);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        String[] labels = {"Full name *", "Phone (11 digits) *", "Birth date (YYYY-MM-DD) *", "Address",
                "Emergency contact (11 digits)", "Allergies"};
        JTextField[] fields = {name, phone, birth, address, emergency, allergies};
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        for (int i = 0; i < fields.length; i++) {
            g.gridx = 0; g.gridy = i * 2;
            g.insets = new Insets(6, 0, 3, 0);
            JLabel l = new JLabel(labels[i]);
            l.setFont(UIKit.font(12, true));
            l.setForeground(UIKit.SECONDARY_TEXT);
            form.add(l, g);
            g.gridy = i * 2 + 1;
            g.insets = new Insets(0, 0, 4, 0);
            UIKit.styleTextField(fields[i]);
            form.add(fields[i], g);
        }
        if (!isNew) {
            g.gridy = fields.length * 2;
            g.insets = new Insets(8, 0, 0, 0);
            form.add(active, g);
        }

        JButton save = new JButton(isNew ? "Register Patient" : "Save Changes");
        UIKit.stylePrimaryButton(save);
        JButton cancel = new JButton("Cancel");
        UIKit.styleSecondaryButton(cancel);
        cancel.addActionListener(e -> dialog.dispose());
        save.addActionListener(e -> {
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
                UIKit.showSuccess(this, isNew ? "Patient registered." : "Patient updated.");
            } catch (HospitalException ex) {
                error.setText(ex.getMessage());
            }
        });

        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.setOpaque(false);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(cancel);
        buttons.add(save);
        bottom.add(error, BorderLayout.NORTH);
        bottom.add(buttons, BorderLayout.SOUTH);

        root.add(head, BorderLayout.NORTH);
        root.add(form, BorderLayout.CENTER);
        root.add(bottom, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        UIKit.bindEscape(dialog);
        dialog.getRootPane().setDefaultButton(save);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(440, 0));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void openProfile(Patient p) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Patient Profile — " + p.getName(), Dialog.ModalityType.APPLICATION_MODAL);

        JPanel root = UIKit.createGradientPanel();
        root.setLayout(new BorderLayout(0, 14));
        root.setBorder(new EmptyBorder(0, 0, 14, 0));

        // High-contrast rich header gradient
        JPanel head = new JPanel(new BorderLayout(14, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setPaint(new LinearGradientPaint(0, 0, getWidth(), getHeight(),
                        new float[]{0f, 1f},
                        new Color[]{new Color(0x0F294A), new Color(0x1E3A8A)}));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(UIKit.BORDER_COLOR);
                g2.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
                g2.dispose();
            }
        };
        head.setOpaque(false);
        head.setBorder(new EmptyBorder(18, 22, 18, 22));

        JPanel names = new JPanel();
        names.setOpaque(false);
        names.setLayout(new BoxLayout(names, BoxLayout.Y_AXIS));
        JLabel pName = new JLabel(p.getName());
        pName.setFont(UIKit.font(21, true));
        pName.setForeground(Color.WHITE);
        JLabel meta = new JLabel(p.getId() + "   •   " + p.getAge() + " years   •   " + p.getPhone());
        meta.setFont(UIKit.font(13, false));
        meta.setForeground(new Color(0xCBD5E1));
        names.add(pName);
        names.add(Box.createVerticalStrut(3));
        names.add(meta);
        head.add(names, BorderLayout.CENTER);

        if (p.getAllergies() != null && !p.getAllergies().isBlank()) {
            JPanel warnWrap = new JPanel(new GridBagLayout());
            warnWrap.setOpaque(false);
            warnWrap.add(UIKit.createBadge("Allergies: " + p.getAllergies(),
                    UIKit.ERROR_COLOR, new Color(239, 68, 68, 50)));
            head.add(warnWrap, BorderLayout.EAST);
        }

        JTabbedPane tabs = new JTabbedPane();
        UIKit.styleTabbedPane(tabs);
        tabs.setBorder(new EmptyBorder(0, 18, 0, 18));
        tabs.addTab("Details", detailsTab(p));
        tabs.addTab("Appointments", appointmentsTab(p));
        tabs.addTab("Medical history", listTab(historyProvider.apply(p.getId()), "No consultations recorded yet."));
        tabs.addTab("Invoices", listTab(invoiceProvider.apply(p.getId()), "No invoices yet."));

        JButton close = new JButton("Close");
        UIKit.stylePrimaryButton(close);
        close.addActionListener(e -> dialog.dispose());
        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 18, 0));
        foot.setOpaque(false);
        foot.add(close);

        root.add(head, BorderLayout.NORTH);
        root.add(tabs, BorderLayout.CENTER);
        root.add(foot, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        UIKit.bindEscape(dialog);
        dialog.getRootPane().setDefaultButton(close);
        dialog.setSize(680, 480);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private JComponent detailsTab(Patient p) {
        JPanel box = UIKit.createCard(new BoxLayout(new JPanel(), BoxLayout.Y_AXIS));
        JPanel inner = new JPanel();
        inner.setOpaque(false);
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));
        inner.add(line("Birth date", p.getBirthDate().format(DAY_TIME)));
        inner.add(line("Address", p.getAddress().isEmpty() ? "—" : p.getAddress()));
        inner.add(line("Emergency", p.getEmergencyContact().isEmpty() ? "—" : p.getEmergencyContact()));
        inner.add(line("Allergies", p.getAllergies().isEmpty() ? "None recorded" : p.getAllergies()));
        inner.add(line("Status", p.isActive() ? "Active" : "Inactive"));
        LocalDate last = appointments.lastVisit(p.getId());
        inner.add(line("Last visit", last == null ? "—" : last.format(DAY_TIME)));
        JPanel card = UIKit.createCard(new BorderLayout());
        card.add(inner, BorderLayout.NORTH);
        return card;
    }

    private JComponent appointmentsTab(Patient p) {
        DefaultTableModel m = new DefaultTableModel(new Object[]{"Date", "Time", "Doctor", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        for (Appointment a : appointments.forPatient(p.getId())) {
            Doctor d = appointments.findDoctor(a.getDoctorId());
            m.addRow(new Object[]{a.getStartTime().toLocalDate().format(DAY_TIME),
                    a.getStartTime().toLocalTime().format(HOUR),
                    d == null ? a.getDoctorId() : d.getName(), a.getStatus()});
        }
        if (m.getRowCount() == 0) return listTab(List.of(), "No appointments yet.");
        JTable t = new JTable(m);
        UIKit.styleTable(t);
        t.getColumnModel().getColumn(3).setCellRenderer(UIKit.createStatusBadgeRenderer());
        JScrollPane scroll = new JScrollPane(t);
        UIKit.styleScrollPane(scroll);
        return scroll;
    }

    private JComponent listTab(List<String> lines, String emptyText) {
        JPanel box = UIKit.createCard(new BorderLayout());
        if (lines.isEmpty()) {
            box.add(UIKit.createEmptyState(emptyText, "Records will appear here once created."), BorderLayout.CENTER);
        } else {
            JList<String> list = new JList<>(lines.toArray(new String[0]));
            UIKit.styleList(list);
            JScrollPane scroll = new JScrollPane(list);
            UIKit.styleScrollPane(scroll);
            box.add(scroll, BorderLayout.CENTER);
        }
        return box;
    }

    private static void setChosen(JButton button, boolean chosen) {
        if (chosen) UIKit.stylePrimaryButton(button);
        else UIKit.styleSecondaryButton(button);
        button.setBorder(new EmptyBorder(7, 14, 7, 14));
    }
}
