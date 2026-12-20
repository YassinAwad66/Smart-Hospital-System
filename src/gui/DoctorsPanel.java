package gui;

import exceptions.HospitalException;
import model.*;
import service.AdminService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

public class DoctorsPanel extends JPanel {
    private static final DateTimeFormatter SCHED_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final AdminService service;
    private final JComboBox<Department> filter = new JComboBox<>();
    private final JTextField search = new JTextField(16);
    private final JLabel countBadge = UIKit.createBadge("0 doctors", UIKit.ACCENT_COLOR,
            UIKit.withAlpha(UIKit.ACCENT_COLOR, 34));
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Name", "Specialty", "Department", "Phone", "Hours", "Slot (min)", "Fee", "Status"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

    public DoctorsPanel(AdminService service) {
        this.service = service;
        setLayout(new BorderLayout(0, 14));
        setBorder(new EmptyBorder(20, 22, 20, 22));
        UIKit.stylePanel(this);

        // Header
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Doctors & Departments");
        UIKit.styleTitle(title);
        JLabel sub = new JLabel("Configure medical specialists, working hours, consultation fees, and departments.");
        UIKit.styleSecondaryLabel(sub);
        titles.add(title);
        titles.add(Box.createVerticalStrut(3));
        titles.add(sub);

        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        header.add(titles, BorderLayout.WEST);
        JPanel badgeWrap = new JPanel(new GridBagLayout());
        badgeWrap.setOpaque(false);
        badgeWrap.add(countBadge);
        header.add(badgeWrap, BorderLayout.EAST);

        // Toolbar card
        JPanel toolbar = UIKit.createCard(new BorderLayout(12, 0));
        toolbar.setBorder(new EmptyBorder(10, 14, 10, 14));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        JPanel searchBox = UIKit.createSearchField(search, "Search doctor name or ID");
        searchBox.setPreferredSize(new Dimension(210, 38));
        UIKit.styleComboBox(filter);
        filter.setPreferredSize(new Dimension(170, 38));
        left.add(searchBox);
        left.add(filter);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        right.add(actionButton("Add doctor", true, false, UIKit.Glyph.PLUS, () -> edit(null)));
        right.add(actionButton("Edit", false, false, null, () -> edit(selected())));
        right.add(actionButton("Schedule", false, false, UIKit.Glyph.SCHEDULE, this::schedule));
        right.add(actionButton("Add department", false, false, null, this::addDepartment));
        right.add(actionButton("Deactivate", false, true, null, this::deactivate));

        toolbar.add(left, BorderLayout.WEST);
        toolbar.add(right, BorderLayout.EAST);

        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        top.add(header, BorderLayout.NORTH);
        top.add(toolbar, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        // Table card
        UIKit.styleTable(table);
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        int[] widths = {75, 165, 145, 145, 120, 115, 80, 72, 100};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        table.getColumnModel().getColumn(8).setCellRenderer(UIKit.createStatusBadgeRenderer());
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    try { edit(selected()); } catch (HospitalException ex) { UIKit.showError(DoctorsPanel.this, ex.getMessage()); }
                }
            }
        });

        JScrollPane scroll = new JScrollPane(table);
        UIKit.styleScrollPane(scroll);
        JPanel tableCard = UIKit.createCard(new BorderLayout(0, 8));
        tableCard.setBorder(new EmptyBorder(6, 6, 10, 6));
        tableCard.add(scroll, BorderLayout.CENTER);
        JLabel hint = new JLabel("  Tip: Double-click any doctor row to update details or working schedule.");
        UIKit.styleSecondaryLabel(hint);
        tableCard.add(hint, BorderLayout.SOUTH);
        add(tableCard, BorderLayout.CENTER);

        reloadDepartments();
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { refresh(); }
            @Override public void removeUpdate(DocumentEvent e) { refresh(); }
            @Override public void changedUpdate(DocumentEvent e) { refresh(); }
        });
        filter.addActionListener(e -> refresh());
        refresh();
    }

    private JButton actionButton(String label, boolean primary, boolean danger, UIKit.Glyph glyph, Runnable action) {
        JButton button = new JButton(label);
        if (danger) UIKit.styleDangerButton(button);
        else if (primary) UIKit.stylePrimaryButton(button);
        else UIKit.styleSecondaryButton(button);
        if (glyph != null) {
            button.setIcon(UIKit.createGlyphIcon(glyph, primary || danger ? Color.WHITE : UIKit.SECONDARY_TEXT, 14));
            button.setIconTextGap(6);
        }
        button.addActionListener(e -> {
            try { action.run(); }
            catch (HospitalException ex) { UIKit.showError(this, ex.getMessage()); }
        });
        return button;
    }

    private void reloadDepartments() {
        filter.removeAllItems();
        filter.addItem(new Department("ALL", "All departments"));
        for (Department department : service.getDepartments()) filter.addItem(department);
    }

    public void refresh() {
        model.setRowCount(0);
        Department chosen = (Department) filter.getSelectedItem();
        String query = search.getText().trim().toLowerCase(Locale.ROOT);
        int total = 0;
        for (Doctor d : service.getDoctors()) {
            total++;
            if (chosen != null && !chosen.getId().equals("ALL") && !chosen.getId().equals(d.getDepartmentId())) continue;
            if (!query.isEmpty()
                    && !d.getName().toLowerCase(Locale.ROOT).contains(query)
                    && !d.getId().toLowerCase(Locale.ROOT).contains(query)
                    && !d.getSpecialty().toLowerCase(Locale.ROOT).contains(query)) continue;
            String department = service.getDepartments().stream().filter(x -> x.getId().equals(d.getDepartmentId()))
                    .map(Department::getName).findFirst().orElse(d.getDepartmentId());
            model.addRow(new Object[]{
                    d.getId(), d.getName(), d.getSpecialty(), department, d.getPhone(),
                    d.getStartTime() + " – " + d.getEndTime(), d.getSlotMinutes(), d.getFee().toPlainString(),
                    d.isActive()
            });
        }
        countBadge.setText(model.getRowCount() + " of " + total + " doctors");
    }

    private Doctor selected() {
        int row = table.getSelectedRow();
        if (row < 0) throw new HospitalException("Select a doctor first.");
        String id = model.getValueAt(table.convertRowIndexToModel(row), 0).toString();
        return service.getDoctors().stream().filter(d -> d.getId().equals(id)).findFirst()
                .orElseThrow(() -> new HospitalException("Doctor not found."));
    }

    private void addDepartment() {
        JTextField nameField = new JTextField(22);
        UIKit.styleTextField(nameField);
        JPanel form = new JPanel(new BorderLayout(0, 6));
        form.setOpaque(false);
        JLabel lbl = new JLabel("Department name");
        lbl.setFont(UIKit.font(12, true));
        lbl.setForeground(UIKit.SECONDARY_TEXT);
        form.add(lbl, BorderLayout.NORTH);
        form.add(nameField, BorderLayout.CENTER);
        if (!UIKit.showFormDialog(this, "Add Department", "Create a new hospital department.", form, "Save Department")) {
            return;
        }
        service.saveDepartment(new Department(UUID.randomUUID().toString(), nameField.getText()));
        reloadDepartments();
        refresh();
        UIKit.showSuccess(this, "Department saved.");
    }

    private void edit(Doctor existing) {
        if (service.getDepartments().isEmpty()) throw new HospitalException("Add a department first.");
        JTextField name = new JTextField(existing == null ? "" : existing.getName(), 18);
        JTextField phone = new JTextField(existing == null ? "" : existing.getPhone(), 18);
        JTextField specialty = new JTextField(existing == null ? "" : existing.getSpecialty(), 18);
        JComboBox<Department> department = new JComboBox<>();
        for (Department item : service.getDepartments()) {
            department.addItem(item);
            if (existing != null && item.getId().equals(existing.getDepartmentId())) department.setSelectedItem(item);
        }
        JTextField start = new JTextField(existing == null ? "09:00" : existing.getStartTime().toString(), 8);
        JTextField end = new JTextField(existing == null ? "15:00" : existing.getEndTime().toString(), 8);
        JTextField slot = new JTextField(existing == null ? "30" : String.valueOf(existing.getSlotMinutes()), 8);
        JTextField fee = new JTextField(existing == null ? "" : existing.getFee().toPlainString(), 8);
        JCheckBox active = new JCheckBox("Doctor is active", existing == null || existing.isActive());

        for (JTextField f : new JTextField[]{name, phone, specialty, start, end, slot, fee}) UIKit.styleTextField(f);
        UIKit.styleComboBox(department);
        UIKit.styleCheckBox(active);

        JPanel days = new JPanel(new GridLayout(2, 4, 6, 4));
        days.setOpaque(false);
        Map<DayOfWeek, JCheckBox> boxes = new EnumMap<>(DayOfWeek.class);
        for (DayOfWeek day : DayOfWeek.values()) {
            JCheckBox check = new JCheckBox(day.name().substring(0, 3),
                    existing != null && existing.getWorkingDays().contains(day));
            UIKit.styleCheckBox(check);
            boxes.put(day, check);
            days.add(check);
        }

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 0.5;
        g.insets = new Insets(4, 6, 4, 6);

        addPair(form, g, 0, 0, "Full name", name);
        addPair(form, g, 1, 0, "Phone (11 digits)", phone);
        addPair(form, g, 0, 1, "Specialty", specialty);
        addPair(form, g, 1, 1, "Department", department);
        addPair(form, g, 0, 2, "Start time (HH:mm)", start);
        addPair(form, g, 1, 2, "End time (HH:mm)", end);
        addPair(form, g, 0, 3, "Slot duration (min)", slot);
        addPair(form, g, 1, 3, "Consultation fee", fee);

        g.gridx = 0; g.gridy = 8; g.gridwidth = 2; g.insets = new Insets(8, 6, 4, 6);
        JLabel daysLbl = new JLabel("Working days");
        daysLbl.setFont(UIKit.font(12, true));
        daysLbl.setForeground(UIKit.SECONDARY_TEXT);
        form.add(daysLbl, g);
        g.gridy = 9; g.insets = new Insets(0, 6, 6, 6);
        form.add(days, g);
        g.gridy = 10; g.insets = new Insets(4, 6, 0, 6);
        form.add(active, g);

        String title = existing == null ? "Add New Doctor" : "Edit Doctor Profile";
        String sub = existing == null ? "Register doctor details, fee, and weekly schedule."
                : "Updating " + existing.getName();

        while (UIKit.showFormDialog(this, title, sub, form, existing == null ? "Save Doctor" : "Save Changes")) {
            try {
                Set<DayOfWeek> working = EnumSet.noneOf(DayOfWeek.class);
                boxes.forEach((day, box) -> { if (box.isSelected()) working.add(day); });
                Department selected = (Department) department.getSelectedItem();
                Doctor doctor = new Doctor(existing == null ? UUID.randomUUID().toString() : existing.getId(),
                        name.getText(), phone.getText(), selected.getId(), specialty.getText(), working,
                        LocalTime.parse(start.getText().trim()), LocalTime.parse(end.getText().trim()),
                        Integer.parseInt(slot.getText().trim()), new BigDecimal(fee.getText().trim()), active.isSelected());
                if (existing != null && existing.isActive() && !doctor.isActive()
                        && !UIKit.showConfirm(this, "Deactivate doctor? Future appointments: " + service.futureAppointments(doctor.getId()))) continue;
                service.saveDoctor(doctor);
                refresh();
                UIKit.showSuccess(this, "Doctor saved.");
                return;
            } catch (DateTimeParseException | NumberFormatException ex) {
                UIKit.showError(this, "Enter valid times (HH:mm), slot minutes, and fee.");
            } catch (HospitalException ex) {
                UIKit.showError(this, ex.getMessage());
            }
        }
    }

    private void addPair(JPanel form, GridBagConstraints g, int col, int rowPair, String label, Component comp) {
        g.gridwidth = 1;
        g.gridx = col;
        g.gridy = rowPair * 2;
        g.insets = new Insets(4, 6, 2, 6);
        JLabel l = new JLabel(label);
        l.setFont(UIKit.font(12, true));
        l.setForeground(UIKit.SECONDARY_TEXT);
        form.add(l, g);
        g.gridy = rowPair * 2 + 1;
        g.insets = new Insets(0, 6, 6, 6);
        form.add(comp, g);
    }

    private void deactivate() {
        Doctor doctor = selected();
        long count = service.futureAppointments(doctor.getId());
        if (UIKit.showConfirm(this, "Deactivate " + doctor.getName() + "? Future appointments: " + count)) {
            service.deactivateDoctor(doctor.getId());
            refresh();
            UIKit.showSuccess(this, "Doctor deactivated.");
        }
    }

    private void schedule() {
        Doctor doctor = selected();
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Doctor Schedule — " + doctor.getName(), Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JPanel root = UIKit.createGradientPanel();
        root.setLayout(new BorderLayout(0, 14));
        root.setBorder(new EmptyBorder(20, 22, 18, 22));

        JPanel info = UIKit.createCard(new GridLayout(0, 1, 0, 4));
        info.setBorder(new EmptyBorder(12, 16, 12, 16));
        JLabel name = new JLabel(doctor.getName() + "  •  " + doctor.getSpecialty());
        UIKit.styleHeading(name);
        JLabel hours = new JLabel("Hours: " + doctor.getStartTime() + " – " + doctor.getEndTime()
                + "   |   Slot: " + doctor.getSlotMinutes() + " min   |   Days: " + doctor.getWorkingDays());
        UIKit.styleSecondaryLabel(hours);
        info.add(name);
        info.add(hours);

        DefaultTableModel rows = new DefaultTableModel(new String[]{"Appointment ID", "Patient ID", "Date & Time", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        for (Appointment appointment : service.doctorAppointments(doctor.getId())) {
            rows.addRow(new Object[]{appointment.getId(), appointment.getPatientId(),
                    appointment.getStartTime().format(SCHED_FMT), appointment.getStatus()});
        }
        JTable schedTable = new JTable(rows);
        UIKit.styleTable(schedTable);
        schedTable.getColumnModel().getColumn(3).setCellRenderer(UIKit.createStatusBadgeRenderer());
        JScrollPane scroll = new JScrollPane(schedTable);
        UIKit.styleScrollPane(scroll);
        scroll.setPreferredSize(new Dimension(560, 260));

        JButton close = new JButton("Close");
        UIKit.stylePrimaryButton(close);
        close.addActionListener(e -> dialog.dispose());
        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        foot.setOpaque(false);
        foot.add(close);

        root.add(info, BorderLayout.NORTH);
        root.add(scroll, BorderLayout.CENTER);
        root.add(foot, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        UIKit.bindEscape(dialog);
        dialog.getRootPane().setDefaultButton(close);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }
}
