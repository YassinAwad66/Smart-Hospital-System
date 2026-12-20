package gui;

import exceptions.HospitalException;
import model.*;
import service.AdminService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.*;

public class UsersPanel extends JPanel {
    private final AdminService service;
    private final JTextField search = new JTextField(16);
    private final JComboBox<String> filter = new JComboBox<>(new String[]{
            "All roles", "ADMIN", "RECEPTIONIST", "DOCTOR", "PHARMACIST", "ACCOUNTANT"});
    private final JLabel countBadge = UIKit.createBadge("0 users", UIKit.ACCENT_COLOR,
            UIKit.withAlpha(UIKit.ACCENT_COLOR, 34));
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Username", "Role", "Doctor ID", "Status"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

    public UsersPanel(AdminService service) {
        this.service = service;
        setLayout(new BorderLayout(0, 14));
        setBorder(new EmptyBorder(20, 22, 20, 22));
        UIKit.stylePanel(this);

        // Header row
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Users & Administration");
        UIKit.styleTitle(title);
        JLabel sub = new JLabel("Manage staff accounts, hospital settings, and role permissions.");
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
        add(header, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        UIKit.styleTabbedPane(tabs);
        tabs.addTab("Users and staff", buildUsersTab());
        tabs.addTab("Settings", settings());
        tabs.addTab("Permissions", permissions());
        add(tabs, BorderLayout.CENTER);

        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { refresh(); }
            @Override public void removeUpdate(DocumentEvent e) { refresh(); }
            @Override public void changedUpdate(DocumentEvent e) { refresh(); }
        });
        filter.addActionListener(e -> refresh());
        refresh();
    }

    private JPanel buildUsersTab() {
        JPanel users = new JPanel(new BorderLayout(0, 12));
        users.setOpaque(false);

        JPanel toolbar = UIKit.createCard(new BorderLayout(12, 0));
        toolbar.setBorder(new EmptyBorder(10, 14, 10, 14));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        JPanel searchBox = UIKit.createSearchField(search, "Search by username or ID");
        searchBox.setPreferredSize(new Dimension(240, 38));
        UIKit.styleComboBox(filter);
        filter.setPreferredSize(new Dimension(150, 38));
        left.add(searchBox);
        left.add(filter);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        JButton addBtn = actionButton("Add user", true, false, UIKit.Glyph.PLUS, () -> edit(null));
        JButton editBtn = actionButton("Edit", false, false, null, () -> edit(selected()));
        JButton deactBtn = actionButton("Deactivate", false, true, null, this::deactivate);
        right.add(addBtn);
        right.add(editBtn);
        right.add(deactBtn);

        toolbar.add(left, BorderLayout.WEST);
        toolbar.add(right, BorderLayout.EAST);

        UIKit.styleTable(table);
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(2).setCellRenderer(UIKit.createStatusBadgeRenderer());
        table.getColumnModel().getColumn(4).setCellRenderer(UIKit.createStatusBadgeRenderer());
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    try { edit(selected()); } catch (HospitalException ex) { UIKit.showError(UsersPanel.this, ex.getMessage()); }
                }
            }
        });

        JScrollPane scroll = new JScrollPane(table);
        UIKit.styleScrollPane(scroll);
        JPanel tableCard = UIKit.createCard(new BorderLayout(0, 8));
        tableCard.setBorder(new EmptyBorder(6, 6, 10, 6));
        tableCard.add(scroll, BorderLayout.CENTER);
        JLabel hint = new JLabel("  Tip: Double-click any user row to edit their account.");
        UIKit.styleSecondaryLabel(hint);
        tableCard.add(hint, BorderLayout.SOUTH);

        users.add(toolbar, BorderLayout.NORTH);
        users.add(tableCard, BorderLayout.CENTER);
        return users;
    }

    private JButton actionButton(String label, boolean primary, boolean danger, UIKit.Glyph glyph, Runnable action) {
        JButton button = new JButton(label);
        if (danger) UIKit.styleDangerButton(button);
        else if (primary) UIKit.stylePrimaryButton(button);
        else UIKit.styleSecondaryButton(button);
        if (glyph != null) {
            button.setIcon(UIKit.createGlyphIcon(glyph, Color.WHITE, 14));
            button.setIconTextGap(6);
        }
        button.addActionListener(e -> {
            try { action.run(); }
            catch (HospitalException ex) { UIKit.showError(this, ex.getMessage()); }
        });
        return button;
    }

    public void refresh() {
        model.setRowCount(0);
        String query = search.getText().trim().toLowerCase(Locale.ROOT);
        int total = 0;
        for (User user : service.getUsers()) {
            total++;
            if (!query.isEmpty()
                    && !user.getUsername().toLowerCase(Locale.ROOT).contains(query)
                    && !user.getId().toLowerCase(Locale.ROOT).contains(query)) continue;
            if (filter.getSelectedIndex() != 0 && !user.getRole().name().equals(filter.getSelectedItem())) continue;
            model.addRow(new Object[]{
                    user.getId(),
                    user.getUsername(),
                    user.getRole(),
                    user.getDoctorId() == null ? "—" : user.getDoctorId(),
                    user.isActive()
            });
        }
        countBadge.setText(model.getRowCount() + " of " + total + " users");
    }

    private User selected() {
        int row = table.getSelectedRow();
        if (row < 0) throw new HospitalException("Select a user first.");
        String id = model.getValueAt(table.convertRowIndexToModel(row), 0).toString();
        return service.getUsers().stream().filter(u -> u.getId().equals(id)).findFirst()
                .orElseThrow(() -> new HospitalException("User not found."));
    }

    private void edit(User existing) {
        JTextField username = new JTextField(existing == null ? "" : existing.getUsername(), 22);
        JPasswordField password = new JPasswordField(22);
        JComboBox<Role> role = new JComboBox<>(Role.values());
        JComboBox<Doctor> doctor = new JComboBox<>();
        doctor.addItem(null);
        for (Doctor d : service.getDoctors()) {
            if (d.isActive() || (existing != null && Objects.equals(d.getId(), existing.getDoctorId()))) {
                doctor.addItem(d);
                if (existing != null && Objects.equals(d.getId(), existing.getDoctorId())) doctor.setSelectedItem(d);
            }
        }
        JCheckBox active = new JCheckBox("Account is active", existing == null || existing.isActive());

        UIKit.styleTextField(username);
        UIKit.stylePasswordField(password);
        UIKit.styleComboBox(role);
        UIKit.styleComboBox(doctor);
        UIKit.styleCheckBox(active);

        if (existing != null) role.setSelectedItem(existing.getRole());
        role.addActionListener(e -> doctor.setEnabled(role.getSelectedItem() == Role.DOCTOR));
        doctor.setEnabled(role.getSelectedItem() == Role.DOCTOR);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(5, 0, 5, 0);
        Object[][] rows = {
                {"Username", username},
                {existing == null ? "Password" : "New password (leave blank to keep)", password},
                {"Role", role},
                {"Linked doctor (for Doctor role)", doctor},
                {"Account status", active}
        };
        for (int i = 0; i < rows.length; i++) {
            g.gridx = 0; g.gridy = i * 2; g.weightx = 1;
            JLabel lbl = new JLabel((String) rows[i][0]);
            lbl.setFont(UIKit.font(12, true));
            lbl.setForeground(UIKit.SECONDARY_TEXT);
            form.add(lbl, g);
            g.gridy = i * 2 + 1;
            form.add((Component) rows[i][1], g);
        }

        String title = existing == null ? "Add New User" : "Edit User Account";
        String sub = existing == null ? "Create credentials and assign a hospital role."
                : "Updating account: " + existing.getUsername();

        while (UIKit.showFormDialog(this, title, sub, form, existing == null ? "Create User" : "Save Changes")) {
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
        if (UIKit.showConfirm(this, "Deactivate account \"" + user.getUsername() + "\"? They will no longer be able to sign in.")) {
            service.deactivateUser(user.getId());
            refresh();
            UIKit.showSuccess(this, "Account deactivated.");
        }
    }

    private JPanel settings() {
        JPanel outer = new JPanel(new BorderLayout());
        outer.setOpaque(false);

        JPanel card = UIKit.createCard(new GridBagLayout());
        card.setBorder(new EmptyBorder(24, 28, 24, 28));
        Properties values = service.loadSettings();
        JTextField name = new JTextField(values.getProperty("hospitalName"), 28);
        JTextField prefix = new JTextField(values.getProperty("tokenPrefix"), 16);
        UIKit.styleTextField(name);
        UIKit.styleTextField(prefix);

        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        g.gridx = 0;

        g.gridy = 0; g.insets = new Insets(0, 0, 4, 0);
        JLabel heading = new JLabel("Hospital Settings");
        UIKit.styleHeading(heading);
        card.add(heading, g);

        g.gridy = 1; g.insets = new Insets(0, 0, 18, 0);
        JLabel desc = new JLabel("Customize the hospital display name and queue token format.");
        UIKit.styleSecondaryLabel(desc);
        card.add(desc, g);

        g.gridy = 2; g.insets = new Insets(4, 0, 4, 0);
        JLabel nameLabel = new JLabel("Hospital name");
        nameLabel.setFont(UIKit.font(12, true));
        nameLabel.setForeground(UIKit.SECONDARY_TEXT);
        card.add(nameLabel, g);

        g.gridy = 3; g.insets = new Insets(0, 0, 14, 0);
        card.add(name, g);

        g.gridy = 4; g.insets = new Insets(4, 0, 4, 0);
        JLabel prefixLabel = new JLabel("Queue token prefix");
        prefixLabel.setFont(UIKit.font(12, true));
        prefixLabel.setForeground(UIKit.SECONDARY_TEXT);
        card.add(prefixLabel, g);

        g.gridy = 5; g.insets = new Insets(0, 0, 20, 0);
        card.add(prefix, g);

        g.gridy = 6; g.insets = new Insets(0, 0, 0, 0);
        g.fill = GridBagConstraints.NONE;
        g.anchor = GridBagConstraints.WEST;
        JButton saveBtn = actionButton("Save settings", true, false, UIKit.Glyph.CHECK, () -> {
            service.saveSettings(name.getText(), prefix.getText());
            UIKit.showSuccess(this, "Settings saved. Hospital title updates at next login; queue prefix needs QueueService integration.");
        });
        card.add(saveBtn, g);

        outer.add(card, BorderLayout.NORTH);
        return outer;
    }

    private JPanel permissions() {
        String[] screens = {"Dashboard", "Users", "Doctors", "Reports", "Activity", "Patients",
                "Appointments", "Queue", "Consultation", "Schedule", "Pharmacy", "Billing"};
        String[] cols = new String[screens.length + 1];
        cols[0] = "Role";
        System.arraycopy(screens, 0, cols, 1, screens.length);

        DefaultTableModel rows = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        for (Role role : Role.values()) {
            Object[] row = new Object[cols.length];
            row[0] = role;
            for (int i = 0; i < screens.length; i++) {
                row[i + 1] = role.canOpen(screens[i]);
            }
            rows.addRow(row);
        }

        JTable permTable = new JTable(rows);
        UIKit.styleTable(permTable);
        permTable.setRowHeight(46);
        permTable.getColumnModel().getColumn(0).setPreferredWidth(125);
        permTable.getColumnModel().getColumn(0).setCellRenderer(UIKit.createStatusBadgeRenderer());

        DefaultTableCellRenderer checkRenderer = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object value, boolean sel,
                                                                   boolean focus, int row, int col) {
                super.getTableCellRendererComponent(t, "", sel, false, row, col);
                setHorizontalAlignment(SwingConstants.CENTER);
                setBackground(sel ? new Color(37, 99, 235, 165)
                        : row % 2 == 0 ? UIKit.SURFACE_COLOR : new Color(0x1C2B42));
                boolean allowed = Boolean.TRUE.equals(value);
                setText(allowed ? "✓" : "—");
                setFont(UIKit.font(allowed ? 15 : 13, true));
                setForeground(allowed ? UIKit.SUCCESS_COLOR : UIKit.MUTED_TEXT);
                return this;
            }
        };
        for (int c = 1; c < permTable.getColumnCount(); c++) {
            permTable.getColumnModel().getColumn(c).setCellRenderer(checkRenderer);
        }

        JScrollPane scroll = new JScrollPane(permTable);
        UIKit.styleScrollPane(scroll);
        JPanel card = UIKit.createCard(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(12, 12, 12, 12));
        JLabel note = new JLabel("Role-based screen access matrix (read-only).");
        UIKit.styleSecondaryLabel(note);
        card.add(note, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }
}
