
package gui;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

import model.Doctor;
import model.QueueEntry;
import service.QueueService;
import service.DataListener;

public class QueuePanel extends JPanel {

    private QueueService queueService;
    private JTable queueTable;
    private DefaultTableModel tableModel;
    private final JComboBox<Doctor> doctorCombo = new JComboBox<>();

    private JLabel waitingLabel;
    private JLabel calledLabel;
    private JLabel inProgressLabel;
    private JLabel averageWaitLabel;

    private JButton checkInButton;
    private JButton setPriorityButton;
    private JButton callNextButton;
    private JButton noResponseButton;
    private JButton startButton;
    private JButton completeButton;

    private DataListener dataListener;

    private JPanel headerPanel;
    private JPanel centerPanel;
    private JPanel footerPanel;

    public QueuePanel(QueueService queueService, List<Doctor> doctors) {

        this.queueService = queueService;
        loadDoctors(doctors);
        initializeComponents();
        initializeTable();

        initializeHeader();
        initializeCenter();
        initializeFooter();

        initializeLayout();
        initializeActions();

        dataListener = new DataListener() {
            @Override
            public void onDataChanged() {
                SwingUtilities.invokeLater(() -> refreshTable());
            }
        };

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

        waitingLabel = new JLabel("Waiting: 0");
        UIKit.styleLabel(waitingLabel);

        calledLabel = new JLabel("Called: 0");
        UIKit.styleLabel(calledLabel);

        inProgressLabel = new JLabel("In Progress: 0");
        UIKit.styleLabel(inProgressLabel);

        averageWaitLabel = new JLabel("Average Wait: 0 min");
        UIKit.styleLabel(averageWaitLabel);

        checkInButton = new JButton("Check In");
        UIKit.stylePrimaryButton(checkInButton);

        setPriorityButton = new JButton("Set Priority");
        UIKit.stylePrimaryButton(setPriorityButton);

        callNextButton = new JButton("Call Next");
        UIKit.stylePrimaryButton(callNextButton);

        noResponseButton = new JButton("No Response");
        UIKit.styleDangerButton(noResponseButton);

        startButton = new JButton("Start Consultation");
        UIKit.stylePrimaryButton(startButton);

        completeButton = new JButton("Complete");
        UIKit.stylePrimaryButton(completeButton);
    }

    private void initializeTable() {

        String[] columns = {
                "ID",
                "Token",
                "Appointment ID",
                "Priority",
                "Status",
                "Waiting Time"
        };

        tableModel = new DefaultTableModel(columns, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        queueTable = new JTable(tableModel);

        // Hide ID column
        queueTable.removeColumn(
                queueTable.getColumnModel().getColumn(0));
    }

    private void initializeHeader() {

        headerPanel = new JPanel(new BorderLayout(10, 10));

        // Doctor selection
        JPanel doctorPanel = new JPanel(
                new FlowLayout(FlowLayout.LEFT));

        doctorPanel.add(new JLabel("Doctor:"));
        doctorPanel.add(doctorCombo);

        UIKit.styleComboBox(doctorCombo);

        // Queue statistics
        JPanel statsPanel = new JPanel(
                new GridLayout(2, 2, 10, 10));

        statsPanel.add(waitingLabel);
        statsPanel.add(calledLabel);
        statsPanel.add(inProgressLabel);
        statsPanel.add(averageWaitLabel);

        headerPanel.add(doctorPanel, BorderLayout.NORTH);
        headerPanel.add(statsPanel, BorderLayout.CENTER);
    }

    private void initializeCenter() {

        centerPanel = new JPanel(new BorderLayout());

        JScrollPane scrollPane = new JScrollPane(queueTable);

        centerPanel.add(scrollPane, BorderLayout.CENTER);
    }

    private void initializeFooter() {

        footerPanel = new JPanel(
                new FlowLayout(FlowLayout.CENTER, 10, 10));

        footerPanel.add(checkInButton);
        footerPanel.add(setPriorityButton);
        footerPanel.add(callNextButton);
        footerPanel.add(noResponseButton);
        footerPanel.add(startButton);
        footerPanel.add(completeButton);
    }

    private void initializeLayout() {

        setLayout(new BorderLayout(10, 10));

        add(headerPanel, BorderLayout.NORTH);
        add(centerPanel, BorderLayout.CENTER);
        add(footerPanel, BorderLayout.SOUTH);
    }

    private void refreshTable() {

        tableModel.setRowCount(0);

        List<QueueEntry> entries = queueService.getAllEntries();

        for (QueueEntry e : entries) {

            tableModel.addRow(new Object[] {
                    e.getId(),
                    e.getToken(),
                    e.getAppointmentId(),
                    e.getPriority(),
                    e.getStatus(),
                    e.getWaitingTimeInMinutes()
            });
        }

        waitingLabel.setText(
                "Waiting: " +
                        queueService.getCountByStatus(
                                QueueEntry.Status.WAITING));

        calledLabel.setText(
                "Called: " +
                        queueService.getCountByStatus(
                                QueueEntry.Status.CALLED));

        inProgressLabel.setText(
                "In Progress: " +
                        queueService.getCountByStatus(
                                QueueEntry.Status.IN_PROGRESS));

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

        long average = 0;

        if (waitingCount > 0) {
            average = totalWaitingTime / waitingCount;
        }

        averageWaitLabel.setText(
                "Average Wait: " + average + " min");
    }

    private void initializeActions() {

        checkInButton.addActionListener(e -> checkInPatient());

        setPriorityButton.addActionListener(e -> setPatientPriority());

        callNextButton.addActionListener(e -> {

            Doctor doctor = (Doctor) doctorCombo.getSelectedItem();
            QueueEntry nextPatient = queueService.callNext(doctor.getId());

            if (nextPatient == null) {
                UIKit.showWarning(this, "No patients are waiting.");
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
                    UIKit.showWarning(
                            this,
                            "Patient must be called before starting consultation.");
                }
            }
        });

        completeButton.addActionListener(e -> {

            String entryId = getSelectedEntryId();

            if (entryId != null) {

                QueueEntry entry = queueService.completeQueueEntry(entryId);

                if (entry == null) {
                    UIKit.showWarning(
                            this,
                            "Patient must be in progress before completion.");
                }
            }
        });
    }

    private void checkInPatient() {

        JTextField appointmentIdField = new JTextField(15);

        JComboBox<QueueEntry.Priority> priorityCombo = new JComboBox<>(QueueEntry.Priority.values());

        JPanel panel = new JPanel(new GridLayout(2, 2, 10, 10));

        panel.add(new JLabel("Appointment ID:"));
        panel.add(appointmentIdField);

        panel.add(new JLabel("Priority:"));
        panel.add(priorityCombo);

        int result = JOptionPane.showConfirmDialog(
                this,
                panel,
                "Patient Check In",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (result != JOptionPane.OK_OPTION) {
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

        if (entryId == null) {
            return;
        }

        JComboBox<QueueEntry.Priority> priorityCombo = new JComboBox<>(QueueEntry.Priority.values());

        int result = JOptionPane.showConfirmDialog(
                this,
                priorityCombo,
                "Select New Priority",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        QueueEntry.Priority priority = (QueueEntry.Priority) priorityCombo.getSelectedItem();

        if (priority != null) {

            boolean updated = queueService.updatePriority(entryId, priority);

            if (!updated) {
                UIKit.showWarning(
                        this,
                        "Priority can only be changed for waiting patients.");
            }
        }
    }

    private String getSelectedEntryId() {

        int selectedRow = queueTable.getSelectedRow();

        if (selectedRow == -1) {

            UIKit.showWarning(
                    this,
                    "Please select a patient first.");

            return null;
        }

        int modelRow = queueTable.convertRowIndexToModel(selectedRow);

        return (String) tableModel.getValueAt(modelRow, 0);
    }
}
