package gui;

import model.Appointment;
import model.Doctor;
import model.Patient;
import model.QueueEntry;
import service.AppointmentService;
import service.PatientService;
import service.QueueService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.time.LocalDate;

public class QueuePanel extends JPanel {

    private final QueueService queueService;
    private final AppointmentService appointments;
    private final PatientService patients;
    private final JComboBox<Doctor> doctors = new JComboBox<>();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[] { "ID", "Token", "Appointment", "Priority", "Status", "Wait" }, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final javax.swing.Timer refreshTimer = new javax.swing.Timer(60000, e -> {

        // Refresh only when the panel is visible
        if (isShowing()) {
            refresh();
        }
    });

    private final JTable table = new JTable(model);
    private final JLabel waiting = new JLabel();
    private final JLabel called = new JLabel();
    private final JLabel progress = new JLabel();
    private final JLabel average = new JLabel();

    public QueuePanel(QueueService queueService, AppointmentService appointments,
                      PatientService patients, List<Doctor> doctorList) {
        this.queueService = queueService;
        this.appointments = appointments;
        this.patients = patients;

        setLayout(new BorderLayout(10, 14));
        setBorder(new EmptyBorder(20, 22, 20, 22));
        UIKit.stylePanel(this);

        doctorList.forEach(doctors::addItem);
        UIKit.styleComboBox(doctors);
        doctors.addActionListener(e -> refresh());

        add(createHeader(), BorderLayout.NORTH);

        UIKit.styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.removeColumn(table.getColumnModel().getColumn(0));

        JScrollPane scroll = new JScrollPane(table);
        UIKit.styleScrollPane(scroll);
        add(scroll, BorderLayout.CENTER);

        JPanel footer = UIKit.createCard(new FlowLayout(FlowLayout.LEFT));
        footer.add(button("Check In", this::checkIn));
        footer.add(button("Set Priority", this::setPriority));
        footer.add(button("Call Next", this::callNext));
        footer.add(button("No Response", this::noResponse));
        add(footer, BorderLayout.SOUTH);

        queueService.addListener(() -> SwingUtilities.invokeLater(this::refresh));

        refresh();
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout(0, 12));
        header.setOpaque(false);

        JLabel title = new JLabel("Live Patient Queue");
        UIKit.styleTitle(title);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(title, BorderLayout.WEST);
        JPanel doctorPicker = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        doctorPicker.setOpaque(false);
        JLabel doctorLabel = new JLabel("Doctor");
        doctorLabel.setForeground(UIKit.TEXT_COLOR);
        doctorPicker.add(doctorLabel);
        doctorPicker.add(doctors);
        top.add(doctorPicker, BorderLayout.EAST);

        JPanel stats = new JPanel(new GridLayout(1, 4, 10, 0));
        stats.setOpaque(false);
        stats.add(UIKit.createKpiCard("Waiting", waiting,
                UIKit.WARNING_COLOR, UIKit.Glyph.CLOCK));
        stats.add(UIKit.createKpiCard("Called", called,
                UIKit.ACCENT_COLOR, UIKit.Glyph.QUEUE));
        stats.add(UIKit.createKpiCard("In Progress", progress,
                UIKit.VIOLET_COLOR, UIKit.Glyph.CONSULTATION));
        stats.add(UIKit.createKpiCard("Average Wait", average,
                UIKit.SUCCESS_COLOR, UIKit.Glyph.ACTIVITY));

        header.add(top, BorderLayout.NORTH);
        header.add(stats, BorderLayout.CENTER);
        return header;
    }

    private JButton button(String text, Runnable action) {
        JButton button = new JButton(text);
        UIKit.styleSecondaryButton(button);

        button.addActionListener(e -> {
            try {
                action.run();
            } catch (RuntimeException ex) {
                UIKit.showError(this, ex.getMessage());
            }
        });

        return button;
    }

    private void refresh() {

        // Preserve the selected queue entry
        String selectedId = null;
        int selectedRow = table.getSelectedRow();

        if (selectedRow >= 0) {
            selectedId = (String) model.getValueAt(
                    table.convertRowIndexToModel(selectedRow), 0);
        }

        model.setRowCount(0);

        Doctor doctor = (Doctor) doctors.getSelectedItem();
        List<QueueEntry> entries = doctor == null
                ? List.of()
                : queueService.getAllEntries(doctor.getId());

        LocalDate today = LocalDate.now();

        long totalWait = 0;

        int waitingCount = 0;
        int calledCount = 0;
        int progressCount = 0;

        for (QueueEntry entry : entries) {

            // Show today's entries only
            if (entry.getCheckInTime() == null
                    || !entry.getCheckInTime().toLocalDate().equals(today)) {
                continue;
            }

            long waitMinutes = entry.getWaitingTimeInMinutes();

            model.addRow(new Object[] {
                    entry.getId(),
                    entry.getToken(),
                    entry.getAppointmentId(),
                    entry.getPriority(),
                    entry.getStatus(),
                    waitMinutes
            });

            // Calculate today's queue statistics
            switch (entry.getStatus()) {

                case WAITING:
                    waitingCount++;
                    totalWait += waitMinutes;
                    break;

                case CALLED:
                    calledCount++;
                    break;

                case IN_PROGRESS:
                    progressCount++;
                    break;

                default:
                    break;
            }
        }

        waiting.setText(String.valueOf(waitingCount));
        called.setText(String.valueOf(calledCount));
        progress.setText(String.valueOf(progressCount));

        average.setText(
                (waitingCount == 0 ? 0 : totalWait / waitingCount)
                        + " min");

        // Restore the selected row after refreshing
        if (selectedId != null) {

            for (int i = 0; i < model.getRowCount(); i++) {

                if (selectedId.equals(model.getValueAt(i, 0))) {

                    int viewRow = table.convertRowIndexToView(i);

                    if (viewRow >= 0) {
                        table.setRowSelectionInterval(viewRow, viewRow);
                    }

                    break;
                }
            }
        }
    }

    private String selectedId() {
        int row = table.getSelectedRow();

        if (row < 0) {
            UIKit.showWarning(this, "Select a patient first.");
            return null;
        }

        return (String) model.getValueAt(
                table.convertRowIndexToModel(row), 0);
    }

    private void checkIn() {
        Doctor doctor = (Doctor) doctors.getSelectedItem();
        if (doctor == null) {
            UIKit.showWarning(this, "Select a doctor first.");
            return;
        }

        JComboBox<AppointmentChoice> appointmentChoices = new JComboBox<>();
        for (Appointment appointment : appointments.bookedToday(doctor.getId())) {
            Patient patient = patients.findById(appointment.getPatientId());
            if (patient != null) {
                appointmentChoices.addItem(new AppointmentChoice(appointment, patient.getName()));
            }
        }
        if (appointmentChoices.getItemCount() == 0) {
            UIKit.showWarning(this, "No booked appointments for today.");
            return;
        }
        JComboBox<QueueEntry.Priority> priority = new JComboBox<>(QueueEntry.Priority.values());
        JPanel form = new JPanel(new GridLayout(0, 1, 8, 8));
        form.setOpaque(false);

        priority.setSelectedItem(QueueEntry.Priority.NORMAL);
        UIKit.styleComboBox(appointmentChoices);
        UIKit.styleComboBox(priority);

        JLabel patientLabel = new JLabel("Patient");
        JLabel priorityLabel = new JLabel("Priority");
        UIKit.styleLabel(patientLabel);
        UIKit.styleLabel(priorityLabel);
        patientLabel.setForeground(Color.WHITE);
        priorityLabel.setForeground(Color.WHITE);

        form.add(patientLabel);
        form.add(appointmentChoices);
        form.add(priorityLabel);
        form.add(priority);

        if (!UIKit.showFormDialog(this, "Check In",
                "Enter appointment details.", form, "Check In")) {
            return;
        }

        try {
            AppointmentChoice choice =
                    (AppointmentChoice) appointmentChoices.getSelectedItem();
            QueueEntry entry = queueService.checkIn(
                    choice.appointment().getId(),
                    (QueueEntry.Priority) priority.getSelectedItem());

            if (entry == null) {
                UIKit.showWarning(this, "Check-in failed.");
                return;
            }

            UIKit.showSuccess(this, "Token: " + entry.getToken());

        } catch (RuntimeException ex) {
            UIKit.showWarning(this, ex.getMessage());
        }
    }

    private static record AppointmentChoice(Appointment appointment, String patientName) {
        @Override
        public String toString() {
            return patientName + " - " + appointment.getStartTime().toLocalTime();
        }
    }

    private void setPriority() {
        String id = selectedId();
        if (id == null)
            return;

        JComboBox<QueueEntry.Priority> box = new JComboBox<>(QueueEntry.Priority.values());
        int row = table.convertRowIndexToModel(table.getSelectedRow());
        box.setSelectedItem(model.getValueAt(row, 3));

        if (!UIKit.showFormDialog(this, "Set Priority",
                "Select a priority.", box, "Save"))
            return;

        if (!queueService.updatePriority(id,
                (QueueEntry.Priority) box.getSelectedItem())) {
            UIKit.showWarning(this, "Only waiting patients can be updated.");
        }
    }

    private void callNext() {
        Doctor doctor = (Doctor) doctors.getSelectedItem();

        if (doctor == null) {
            UIKit.showWarning(this, "Select a doctor first.");
            return;
        }

        QueueEntry entry = queueService.callNext(doctor.getId());

        if (entry == null) {
            UIKit.showWarning(this, "No patients waiting.");
        } else {
            UIKit.showSuccess(this, "Calling token " + entry.getToken());
        }
    }

    private void noResponse() {
        String id = selectedId();
        if (id == null)
            return;

        queueService.noResponse(id);

        QueueEntry updated = queueService.getAllEntries().stream()
                .filter(entry -> id.equals(entry.getId()))
                .findFirst().orElse(null);

        if (updated != null && updated.getStatus() == QueueEntry.Status.NO_SHOW) {
            UIKit.showSuccess(this, "Patient marked as no-show after two missed calls.");
        } else if (updated != null && updated.getStatus() == QueueEntry.Status.WAITING) {
            UIKit.showSuccess(this, "First missed call recorded. Patient returned to waiting.");
        }
    }

    @Override
    public void addNotify() {

        super.addNotify();

        // Start automatic refresh
        refreshTimer.start();
    }

    @Override
    public void removeNotify() {

        // Stop automatic refresh
        refreshTimer.stop();

        super.removeNotify();
    }
}
