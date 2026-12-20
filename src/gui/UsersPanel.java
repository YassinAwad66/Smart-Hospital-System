package gui;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.*;
import model.*;
import service.AdminService;
import exceptions.HospitalException;

public class UsersPanel extends JPanel {
    private final AdminService service;
    private final JTextField search = new JTextField(16);
    private final JComboBox<String> filter = new JComboBox<>(new String[]{
            "All roles", "ADMIN", "RECEPTIONIST", "DOCTOR", "PHARMACIST", "ACCOUNTANT"});
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Username", "Role", "Doctor ID", "Active"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

    public UsersPanel(AdminService service) {
        this.service = service;
        setLayout(new BorderLayout(12, 12));
        UIKit.stylePanel(this);
        JTabbedPane tabs = new JTabbedPane();
        JPanel users = new JPanel(new BorderLayout(10, 10));
        UIKit.stylePanel(users);
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        UIKit.stylePanel(controls);
        UIKit.styleTextField(search);
        UIKit.styleComboBox(filter);
        controls.add(search);
        controls.add(filter);
        button(controls, "Search", this::refresh);
        button(controls, "Add user", () -> edit(null));
        button(controls, "Edit user", () -> edit(selected()));
        button(controls, "Deactivate", this::deactivate);
        users.add(controls, BorderLayout.NORTH);
        UIKit.styleTable(table);
        JScrollPane scroll = new JScrollPane(table);
        users.add(scroll, BorderLayout.CENTER);
        tabs.addTab("Users and staff", users);
        tabs.addTab("Settings", settings());
        tabs.addTab("Permissions", permissions());
        add(tabs, BorderLayout.CENTER);
        search.addActionListener(e -> refresh());
        filter.addActionListener(e -> refresh());
        refresh();
    }

    private void button(JPanel panel, String label, Runnable action) {
        JButton button = new JButton(label);
        UIKit.stylePrimaryButton(button);
        button.addActionListener(e -> {
            try { action.run(); }
            catch (HospitalException ex) { UIKit.showError(this, ex.getMessage()); }
        });
        panel.add(button);
    }
    public void refresh() {
        model.setRowCount(0);
        String query = search.getText().trim().toLowerCase(Locale.ROOT);
        for (User user : service.getUsers()) {
            if (!user.getUsername().toLowerCase(Locale.ROOT).contains(query)
                    && !user.getId().toLowerCase(Locale.ROOT).contains(query)) continue;
            if (filter.getSelectedIndex() != 0 && !user.getRole().name().equals(filter.getSelectedItem())) continue;
            model.addRow(new Object[]{user.getId(), user.getUsername(), user.getRole(), user.getDoctorId(), user.isActive()});
        }
    }
    private User selected() {
        int row = table.getSelectedRow();
        if (row < 0) throw new HospitalException("Select a user first.");
        String id = model.getValueAt(table.convertRowIndexToModel(row), 0).toString();
        return service.getUsers().stream().filter(u -> u.getId().equals(id)).findFirst()
                .orElseThrow(() -> new HospitalException("User not found."));
    }

    private void edit(User existing) {
        JTextField username = new JTextField(existing == null ? "" : existing.getUsername(), 20);
        JPasswordField password = new JPasswordField(20);
        JComboBox<Role> role = new JComboBox<>(Role.values());
        JComboBox<Doctor> doctor = new JComboBox<>();
        doctor.addItem(null);
        for (Doctor d : service.getDoctors()) {
            if (d.isActive() || (existing != null && Objects.equals(d.getId(), existing.getDoctorId()))) {
                doctor.addItem(d);
                if (existing != null && Objects.equals(d.getId(), existing.getDoctorId())) doctor.setSelectedItem(d);
            }
        }
        JCheckBox active = new JCheckBox("Active", existing == null || existing.isActive());
        if (existing != null) role.setSelectedItem(existing.getRole());
        role.addActionListener(e -> doctor.setEnabled(role.getSelectedItem() == Role.DOCTOR));
        doctor.setEnabled(role.getSelectedItem() == Role.DOCTOR);
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Username")); form.add(username);
        form.add(new JLabel(existing == null ? "Password" : "New password (optional)")); form.add(password);
        form.add(new JLabel("Role")); form.add(role);
        form.add(new JLabel("Linked doctor")); form.add(doctor);
        form.add(new JLabel("Account status")); form.add(active);
        while (JOptionPane.showConfirmDialog(this, form, existing == null ? "Add user" : "Edit user",
                JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            char[] chars = password.getPassword();
            try {
                Role selectedRole = (Role) role.getSelectedItem();
                Doctor selectedDoctor = (Doctor) doctor.getSelectedItem();
                String doctorId = selectedRole == Role.DOCTOR && selectedDoctor != null ? selectedDoctor.getId() : null;
                User user;
                if (existing == null) {
                    user = new User(UUID.randomUUID().toString(), username.getText(), new String(chars),
                            selectedRole, doctorId, active.isSelected());
                } else {
                    user = new User(existing);
                    user.setUsername(username.getText());
                    user.setRole(selectedRole);
                    user.setDoctorId(doctorId);
                    user.setActive(active.isSelected());
                    if (chars.length != 0) user.setPassword(new String(chars));
                }
                service.saveUser(user);
                refresh();
                UIKit.showSuccess(this, "User saved.");
                return;
            } catch (HospitalException ex) {
                UIKit.showError(this, ex.getMessage());
            } finally {
                Arrays.fill(chars, '\0');
                password.setText("");
            }
        }
    }
    private void deactivate() {
        User user = selected();
        if (UIKit.showConfirm(this, "Deactivate " + user.getUsername() + "?")) {
            service.deactivateUser(user.getId());
            refresh();
        }
    }
    private JPanel settings() {
        JPanel panel = UIKit.createCard(new GridLayout(0, 2, 10, 10));
        Properties values = service.loadSettings();
        JTextField name = new JTextField(values.getProperty("hospitalName"));
        JTextField prefix = new JTextField(values.getProperty("tokenPrefix"));
        UIKit.styleTextField(name);
        UIKit.styleTextField(prefix);
        JLabel nameLabel = new JLabel("Hospital name");
        JLabel prefixLabel = new JLabel("Queue token prefix");
        UIKit.styleLabel(nameLabel);
        UIKit.styleLabel(prefixLabel);
        panel.add(nameLabel); panel.add(name);
        panel.add(prefixLabel); panel.add(prefix);
        button(panel, "Save settings", () -> {
            service.saveSettings(name.getText(), prefix.getText());
            UIKit.showSuccess(this, "Settings saved. Hospital title updates at next login; queue prefix needs the team QueueService integration.");
        });
        JPanel outer = UIKit.createGradientPanel();
        outer.setLayout(new BorderLayout());
        outer.add(panel, BorderLayout.NORTH);
        return outer;
    }
    private JScrollPane permissions() {
        String[] screens = {"Dashboard", "Users", "Doctors", "Reports", "Activity", "Patients",
                "Appointments", "Queue", "Consultation", "Schedule", "Pharmacy", "Billing"};
        DefaultTableModel rows = new DefaultTableModel(new String[]{"Role", "Allowed screens"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        for (Role role : Role.values()) {
            StringJoiner list = new StringJoiner(", ");
            for (String screen : screens) if (role.canOpen(screen)) list.add(screen);
            rows.addRow(new Object[]{role, list.toString()});
        }
        JTable permissions = new JTable(rows);
        UIKit.styleTable(permissions);
        return new JScrollPane(permissions);
    }
}
