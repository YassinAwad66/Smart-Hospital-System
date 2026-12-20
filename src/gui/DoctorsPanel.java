package gui;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeParseException;
import java.util.*;
import model.*;
import service.AdminService;
import exceptions.HospitalException;

public class DoctorsPanel extends JPanel {
    private final AdminService service;
    private final JComboBox<Department> filter = new JComboBox<>();
    private final JTextField search = new JTextField(14);
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Name", "Specialty", "Department", "Phone", "Hours", "Slot (min)", "Fee", "Active"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

    public DoctorsPanel(AdminService service) {
        this.service = service;
        setLayout(new BorderLayout(10, 10));
        UIKit.stylePanel(this);
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        UIKit.stylePanel(controls);
        UIKit.styleComboBox(filter);
        UIKit.styleTextField(search);
        controls.add(search); controls.add(filter);
        button(controls, "Search", this::refresh);
        button(controls, "Add doctor", () -> edit(null));
        button(controls, "Edit", () -> edit(selected()));
        button(controls, "Deactivate", this::deactivate);
        button(controls, "Add department", this::addDepartment);
        button(controls, "Schedule", this::schedule);
        add(controls, BorderLayout.NORTH);
        UIKit.styleTable(table);
        JScrollPane scroll = new JScrollPane(table);
        add(scroll, BorderLayout.CENTER);
        reloadDepartments();
        search.addActionListener(e -> refresh());
        filter.addActionListener(e -> refresh());
        refresh();
    }
    private void button(JPanel parent, String label, Runnable action) {
        JButton button = new JButton(label);
        UIKit.stylePrimaryButton(button);
        button.addActionListener(e -> {
            try { action.run(); }
            catch (HospitalException ex) { UIKit.showError(this, ex.getMessage()); }
        });
        parent.add(button);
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
        for (Doctor d : service.getDoctors()) {
            if (chosen != null && !chosen.getId().equals("ALL") && !chosen.getId().equals(d.getDepartmentId())) continue;
            if (!d.getName().toLowerCase(Locale.ROOT).contains(query) && !d.getId().toLowerCase(Locale.ROOT).contains(query)) continue;
            String department = service.getDepartments().stream().filter(x -> x.getId().equals(d.getDepartmentId()))
                    .map(Department::getName).findFirst().orElse(d.getDepartmentId());
            model.addRow(new Object[]{d.getId(), d.getName(), d.getSpecialty(), department, d.getPhone(),
                    d.getStartTime() + " - " + d.getEndTime(), d.getSlotMinutes(), d.getFee(), d.isActive()});
        }
    }
    private Doctor selected() {
        int row = table.getSelectedRow();
        if (row < 0) throw new HospitalException("Select a doctor first.");
        String id = model.getValueAt(table.convertRowIndexToModel(row), 0).toString();
        return service.getDoctors().stream().filter(d -> d.getId().equals(id)).findFirst()
                .orElseThrow(() -> new HospitalException("Doctor not found."));
    }
    private void addDepartment() {
        String name = JOptionPane.showInputDialog(this, "Department name:");
        if (name == null) return;
        service.saveDepartment(new Department(UUID.randomUUID().toString(), name));
        reloadDepartments();
        refresh();
        UIKit.showSuccess(this, "Department saved.");
    }
    private void edit(Doctor existing) {
        if (service.getDepartments().isEmpty()) throw new HospitalException("Add a department first.");
        JTextField name = new JTextField(existing == null ? "" : existing.getName());
        JTextField phone = new JTextField(existing == null ? "" : existing.getPhone());
        JTextField specialty = new JTextField(existing == null ? "" : existing.getSpecialty());
        JComboBox<Department> department = new JComboBox<>();
        for (Department item : service.getDepartments()) {
            department.addItem(item);
            if (existing != null && item.getId().equals(existing.getDepartmentId())) department.setSelectedItem(item);
        }
        JTextField start = new JTextField(existing == null ? "09:00" : existing.getStartTime().toString());
        JTextField end = new JTextField(existing == null ? "15:00" : existing.getEndTime().toString());
        JTextField slot = new JTextField(existing == null ? "30" : String.valueOf(existing.getSlotMinutes()));
        JTextField fee = new JTextField(existing == null ? "" : existing.getFee().toPlainString());
        JCheckBox active = new JCheckBox("Active", existing == null || existing.isActive());
        JPanel days = new JPanel(new GridLayout(0, 3));
        Map<DayOfWeek, JCheckBox> boxes = new EnumMap<>(DayOfWeek.class);
        for (DayOfWeek day : DayOfWeek.values()) {
            JCheckBox check = new JCheckBox(day.name().substring(0, 3),
                    existing != null && existing.getWorkingDays().contains(day));
            boxes.put(day, check);
            days.add(check);
        }
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        Object[][] fields = {{"Name", name}, {"Phone", phone}, {"Specialty", specialty}, {"Department", department},
                {"Working days", days}, {"Start (HH:mm)", start}, {"End (HH:mm)", end},
                {"Slot minutes", slot}, {"Consultation fee", fee}, {"Status", active}};
        for (Object[] field : fields) { form.add(new JLabel((String) field[0])); form.add((Component) field[1]); }
        while (JOptionPane.showConfirmDialog(this, form, existing == null ? "Add doctor" : "Edit doctor",
                JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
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
                UIKit.showError(this, "Enter valid times (HH:mm), slot minutes and fee.");
            } catch (HospitalException ex) {
                UIKit.showError(this, ex.getMessage());
            }
        }
    }
    private void deactivate() {
        Doctor doctor = selected();
        long count = service.futureAppointments(doctor.getId());
        if (UIKit.showConfirm(this, "Deactivate " + doctor.getName() + "? Future appointments: " + count)) {
            service.deactivateDoctor(doctor.getId());
            refresh();
        }
    }
    private void schedule() {
        Doctor doctor = selected();
        StringBuilder text = new StringBuilder(doctor.getName() + "\n" + doctor.getWorkingDays()
                + "\n" + doctor.getStartTime() + " - " + doctor.getEndTime() + "\n\nAppointments:\n");
        for (Appointment appointment : service.doctorAppointments(doctor.getId()))
            text.append(appointment.getStartTime()).append(" | ").append(appointment.getStatus()).append("\n");
        JTextArea area = new JTextArea(text.toString(), 15, 45);
        area.setEditable(false);
        JOptionPane.showMessageDialog(this, new JScrollPane(area), "Doctor schedule", JOptionPane.INFORMATION_MESSAGE);
    }
}
