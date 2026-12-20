package gui;

import model.Doctor;
import model.QueueEntry;
import service.DataListener;
import service.QueueService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class QueuePanel extends JPanel {

    private final QueueService queueService;
    private JTable queueTable;
    private DefaultTableModel tableModel;
    private final JComboBox<Doctor> doctorCombo = new JComboBox<>();

    private JLabel waitingValue;
    private JLabel calledValue;
    private JLabel inProgressValue;
    private JLabel averageWaitValue;

    private JButton checkInButton;
    private JButton setPriorityButton;
    private JButton callNextButton;
    private JButton noResponseButton;
    private JButton startButton;
    private JButton completeButton;

    private final DataListener dataListener;

    public QueuePanel(QueueService queueService, List<Doctor> doctors) {
        this.queueService = queueService;
        loadDoctors(doctors);

        setLayout(new BorderLayout(0, 14));
        setBorder(new EmptyBorder(20, 22, 20, 22));
        UIKit.stylePanel(this);

        initializeComponents();
        initializeTable();

        add(buildHeader(), BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);

        initializeActions();

        dataListener = () -> SwingUtilities.invokeLater(this::refreshTable);
        queueService.addListener(dataListener);
        refreshTable();
    }

    private void loadDoctors(List<Doctor> doctors) {
        doctorCombo.removeAllItems();
        for (Doctor doctor : doctors) {
            doctorCombo.addItem(doctor);
        }
    }

    private void initializeComponents() {
        waitingValue = new JLabel("0");
        calledValue = new JLabel("0");
        inProgressValue = new JLabel("0");
        averageWaitValue = new JLabel("0 min");

        checkInButton = new JButton("Check In");
        UIKit.stylePrimaryButton(checkInButton);
        checkInButton.setIcon(UIKit.createGlyphIcon(UIKit.Glyph.PLUS, Color.WHITE, 14));
        checkInButton.setIconTextGap(6);

        setPriorityButton = new JButton("Set Priority");
        UIKit.styleSecondaryButton(setPriorityButton);

        callNextButton = new JButton("Call Next");
        UIKit.stylePrimaryButton(callNextButton);
        callNextButton.setIcon(UIKit.createGlyphIcon(UIKit.Glyph.QUEUE, Color.WHITE, 14));
        callNextButton.setIconTextGap(6);

        startButton = new JButton("Start Consultation");
        UIKit.styleSecondaryButton(startButton);

        completeButton = new JButton("Complete");
        UIKit.styleSecondaryButton(completeButton);
        completeButton.setIcon(UIKit.createGlyphIcon(UIKit.Glyph.CHECK, UIKit.SUCCESS_COLOR, 14));
        completeButton.setIconTextGap(6);

        noResponseButton = new JButton("No Response");
        UIKit.styleDangerButton(noResponseButton);
    }

    private void initializeTable() {
        String[] columns = {"ID", "Token", "Appointment ID", "Priority", "Status", "Waiting Time"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };

        queueTable = new JTable(tableModel) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getRowCount() == 0) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
                    g2.setFont(UIKit.font(14, false));
                    g2.setColor(UIKit.SECONDARY_TEXT);
                    String msg = "No patients in the queue right now. Click Check In to add a patient.";
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(msg, Math.max(12, (getWidth() - fm.stringWidth(msg)) / 2),
                            Math.max(40, getHeight() / 2));
                    g2.dispose();
                }
            }
        };
        UIKit.styleTable(queueTable);
        queueTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        queueTable.setAutoCreateRowSorter(true);

        // Style Token column boldly in accent color
        queueTable.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object value, boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(t, value, sel, false, row, col);
                int[] hover = (int[]) t.getClientProperty("UIKit.hoveredRow");
                setBackground(sel ? new Color(37, 99, 235, 165)
                        : hover != null && row == hover[0] ? UIKit.SURFACE_HOVER
                        : row % 2 == 0 ? UIKit.SURFACE_COLOR : new Color(0x1C2B42));
                setForeground(sel ? Color.WHITE : UIKit.ACCENT_COLOR);
                setFont(UIKit.font(13, true));
                setBorder(new EmptyBorder(0, 12, 0, 10));
                return this;
            }
        });
        queueTable.getColumnModel().getColumn(3).setCellRenderer(UIKit.createStatusBadgeRenderer());
        queueTable.getColumnModel().getColumn(4).setCellRenderer(UIKit.createStatusBadgeRenderer());
        queueTable.getColumnModel().getColumn(5).setCellRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object value, boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(t, value + " min", sel, false, row, col);
                int[] hover = (int[]) t.getClientProperty("UIKit.hoveredRow");
                setBackground(sel ? new Color(37, 99, 235, 165)
                        : hover != null && row == hover[0] ? UIKit.SURFACE_HOVER
                        : row % 2 == 0 ? UIKit.SURFACE_COLOR : new Color(0x1C2B42));
                setForeground(sel ? Color.WHITE : UIKit.SECONDARY_TEXT);
                setBorder(new EmptyBorder(0, 12, 0, 10));
                return this;
            }
        });

        // Hide ID column
        queueTable.removeColumn(queueTable.getColumnModel().getColumn(0));
    }

    private JPanel buildHeader() {
        JPanel top = new JPanel(new BorderLayout(0, 14));
        top.setOpaque(false);

        JPanel titleRow = new JPanel(new BorderLayout(14, 0));
        titleRow.setOpaque(false);

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Live Patient Queue");
        UIKit.styleTitle(title);
        JLabel sub = new JLabel("Track waiting patients, adjust priority, and call the next token.");
        UIKit.styleSecondaryLabel(sub);
        titles.add(title);
        titles.add(Box.createVerticalStrut(3));
        titles.add(sub);

        JPanel doctorCard = UIKit.createCard(new FlowLayout(FlowLayout.LEFT, 10, 0));
        doctorCard.setBorder(new EmptyBorder(8, 12, 8, 12));
        JLabel docLabel = new JLabel("Active Doctor");
        docLabel.setFont(UIKit.font(12, true));
        docLabel.setForeground(UIKit.SECONDARY_TEXT);
        UIKit.styleComboBox(doctorCombo);
        doctorCombo.setPreferredSize(new Dimension(220, 36));
        doctorCard.add(docLabel);
        doctorCard.add(doctorCombo);

        titleRow.add(titles, BorderLayout.WEST);
        JPanel dw = new JPanel(new GridBagLayout());
        dw.setOpaque(false);
        dw.add(doctorCard);
        titleRow.add(dw, BorderLayout.EAST);

        JPanel statsPanel = new JPanel(new GridLayout(1, 4, 14, 0));
        statsPanel.setOpaque(false);
        statsPanel.add(UIKit.createKpiCard("Waiting", waitingValue, UIKit.WARNING_COLOR, UIKit.Glyph.CLOCK));
        statsPanel.add(UIKit.createKpiCard("Called", calledValue, UIKit.ACCENT_COLOR, UIKit.Glyph.QUEUE));
        statsPanel.add(UIKit.createKpiCard("In Progress", inProgressValue, UIKit.VIOLET_COLOR, UIKit.Glyph.CONSULTATION));
        statsPanel.add(UIKit.createKpiCard("Average Wait", averageWaitValue, UIKit.SUCCESS_COLOR, UIKit.Glyph.ACTIVITY));

        top.add(titleRow, BorderLayout.NORTH);
        top.add(statsPanel, BorderLayout.CENTER);
        return top;
    }

    private JPanel buildCenter() {
        JScrollPane scrollPane = new JScrollPane(queueTable);
        UIKit.styleScrollPane(scrollPane);
        JPanel card = UIKit.createCard(new BorderLayout());
        card.setBorder(new EmptyBorder(6, 6, 6, 6));
        card.add(scrollPane, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildFooter() {
        JPanel bar = UIKit.createCard(new BorderLayout(12, 0));
        bar.setBorder(new EmptyBorder(12, 16, 12, 16));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        left.add(checkInButton);
        left.add(setPriorityButton);
        left.add(callNextButton);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        right.add(startButton);
        right.add(completeButton);
        right.add(noResponseButton);

        bar.add(left, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private void refreshTable() {
        tableModel.setRowCount(0);
        List<QueueEntry> entries = queueService.getAllEntries();
        for (QueueEntry e : entries) {
            tableModel.addRow(new Object[]{
                    e.getId(),
                    e.getToken(),
                    e.getAppointmentId(),
                    e.getPriority(),
                    e.getStatus(),
                    e.getWaitingTimeInMinutes()
            });
        }
        waitingValue.setText(String.valueOf(queueService.getCountByStatus(QueueEntry.Status.WAITING)));
        calledValue.setText(String.valueOf(queueService.getCountByStatus(QueueEntry.Status.CALLED)));
        inProgressValue.setText(String.valueOf(queueService.getCountByStatus(QueueEntry.Status.IN_PROGRESS)));
        updateAverageWaitTime(entries);
    }

    private void updateAverageWaitTime(List<QueueEntry> entries) {
        long totalWaitingTime = 0;
        int waitingCount = 0;
        for (QueueEntry entry : entries) {
            if (entry.getStatus() == QueueEntry.Status.WAITING) {
                totalWaitingTime += entry.getWaitingTimeInMinutes();
                waitingCount++;
            }
        }
        long average = waitingCount > 0 ? totalWaitingTime / waitingCount : 0;
        averageWaitValue.setText(average + " min");
    }

    private void initializeActions() {
        checkInButton.addActionListener(e -> checkInPatient());
        setPriorityButton.addActionListener(e -> setPatientPriority());

        callNextButton.addActionListener(e -> {
            Doctor doctor = (Doctor) doctorCombo.getSelectedItem();
            if (doctor == null) {
                UIKit.showWarning(this, "Please select an active doctor first.");
                return;
            }
            QueueEntry nextPatient = queueService.callNext(doctor.getId());
            if (nextPatient == null) {
                UIKit.showWarning(this, "No patients are waiting.");
            } else {
                UIKit.showSuccess(this, "Calling token " + nextPatient.getToken() + ".");
            }
        });

        noResponseButton.addActionListener(e -> {
            String entryId = getSelectedEntryId();
            if (entryId != null) {
                queueService.noResponse(entryId);
            }
        });

        startButton.addActionListener(e -> {
            String entryId = getSelectedEntryId();
            if (entryId != null) {
                QueueEntry entry = queueService.startConsultation(entryId);
                if (entry == null) {
                    UIKit.showWarning(this, "Patient must be called before starting consultation.");
                }
            }
        });

        completeButton.addActionListener(e -> {
            String entryId = getSelectedEntryId();
            if (entryId != null) {
                QueueEntry entry = queueService.completeQueueEntry(entryId);
                if (entry == null) {
                    UIKit.showWarning(this, "Patient must be in progress before completion.");
                }
            }
        });
    }

    private void checkInPatient() {
        JTextField appointmentIdField = new JTextField(18);
        JComboBox<QueueEntry.Priority> priorityCombo = new JComboBox<>(QueueEntry.Priority.values());
        UIKit.styleTextField(appointmentIdField);
        UIKit.styleComboBox(priorityCombo);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        g.gridx = 0;

        g.gridy = 0; g.insets = new Insets(4, 0, 4, 0);
        JLabel l1 = new JLabel("Appointment ID");
        l1.setFont(UIKit.font(12, true)); l1.setForeground(UIKit.SECONDARY_TEXT);
        form.add(l1, g);
        g.gridy = 1; g.insets = new Insets(0, 0, 12, 0);
        form.add(appointmentIdField, g);

        g.gridy = 2; g.insets = new Insets(4, 0, 4, 0);
        JLabel l2 = new JLabel("Queue priority");
        l2.setFont(UIKit.font(12, true)); l2.setForeground(UIKit.SECONDARY_TEXT);
        form.add(l2, g);
        g.gridy = 3; g.insets = new Insets(0, 0, 4, 0);
        form.add(priorityCombo, g);

        if (!UIKit.showFormDialog(this, "Patient Check In", "Issue a queue token for an appointment.", form, "Check In")) {
            return;
        }

        String appointmentId = appointmentIdField.getText().trim();
        QueueEntry.Priority priority = (QueueEntry.Priority) priorityCombo.getSelectedItem();
        if (appointmentId.isEmpty()) {
            UIKit.showWarning(this, "Please enter Appointment ID.");
            return;
        }
        if (priority == null) {
            UIKit.showWarning(this, "Please select a priority.");
            return;
        }
        queueService.checkIn(appointmentId, priority);
    }

    private void setPatientPriority() {
        String entryId = getSelectedEntryId();
        if (entryId == null) return;

        JComboBox<QueueEntry.Priority> priorityCombo = new JComboBox<>(QueueEntry.Priority.values());
        UIKit.styleComboBox(priorityCombo);
        JPanel form = new JPanel(new BorderLayout(0, 6));
        form.setOpaque(false);
        JLabel lbl = new JLabel("New priority level");
        lbl.setFont(UIKit.font(12, true)); lbl.setForeground(UIKit.SECONDARY_TEXT);
        form.add(lbl, BorderLayout.NORTH);
        form.add(priorityCombo, BorderLayout.CENTER);

        if (!UIKit.showFormDialog(this, "Update Queue Priority", "Urgent patients are called first.", form, "Update Priority")) {
            return;
        }
        QueueEntry.Priority priority = (QueueEntry.Priority) priorityCombo.getSelectedItem();
        if (priority != null) {
            boolean updated = queueService.updatePriority(entryId, priority);
            if (!updated) {
                UIKit.showWarning(this, "Priority can only be changed for waiting patients.");
            }
        }
    }

    private String getSelectedEntryId() {
        int selectedRow = queueTable.getSelectedRow();
        if (selectedRow == -1) {
            UIKit.showWarning(this, "Please select a patient first.");
            return null;
        }
        int modelRow = queueTable.convertRowIndexToModel(selectedRow);
        return (String) tableModel.getValueAt(modelRow, 0);
    }
}
