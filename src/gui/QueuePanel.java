package gui;

import model.Doctor;
import model.QueueEntry;
import service.QueueService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class QueuePanel extends JPanel {

    private final QueueService queueService;
    private final JComboBox<Doctor> doctors = new JComboBox<>();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[] { "ID", "Token", "Appointment", "Priority", "Status", "Wait" }, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final JTable table = new JTable(model);
    private final JLabel waiting = new JLabel();
    private final JLabel called = new JLabel();
    private final JLabel progress = new JLabel();
    private final JLabel average = new JLabel();

    public QueuePanel(QueueService queueService, List<Doctor> doctorList) {
        this.queueService = queueService;

        setLayout(new BorderLayout(10, 14));
        setBorder(new EmptyBorder(20, 22, 20, 22));
        UIKit.stylePanel(this);

        doctorList.forEach(doctors::addItem);
        UIKit.styleComboBox(doctors);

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
        top.add(doctors, BorderLayout.EAST);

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

        model.setRowCount(0);

        List<QueueEntry> entries = queueService.getAllEntries();

        long total = 0;
        int waitingCount = 0;
        int calledCount = 0;
        int progressCount = 0;

        for (QueueEntry entry : entries) {

            if (entry.getCheckInTime() == null
                    || !entry.getCheckInTime().toLocalDate()
                            .equals(java.time.LocalDate.now())) {
                continue;
            }

            model.addRow(new Object[] {
                    entry.getId(),
                    entry.getToken(),
                    entry.getAppointmentId(),
                    entry.getPriority(),
                    entry.getStatus(),
                    entry.getWaitingTimeInMinutes()
            });

            if (entry.getStatus() == QueueEntry.Status.WAITING) {
                total += entry.getWaitingTimeInMinutes();
                waitingCount++;
            }

            if (entry.getStatus() == QueueEntry.Status.CALLED) {
                calledCount++;
            }

            if (entry.getStatus() == QueueEntry.Status.IN_PROGRESS) {
                progressCount++;
            }
        }

        waiting.setText(String.valueOf(waitingCount));
        called.setText(String.valueOf(calledCount));
        progress.setText(String.valueOf(progressCount));

        average.setText(
                (waitingCount == 0 ? 0 : total / waitingCount)
                        + " min");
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
        JTextField id = new JTextField(18);
        JComboBox<QueueEntry.Priority> priority = new JComboBox<>(QueueEntry.Priority.values());

        JPanel form = new JPanel(new GridLayout(0, 1, 5, 5));
        form.add(new JLabel("Appointment ID"));
        form.add(id);
        form.add(new JLabel("Priority"));
        form.add(priority);

        if (!UIKit.showFormDialog(this, "Check In",
                "Enter appointment details.", form, "Check In"))
            return;

        QueueEntry entry = queueService.checkIn(
                id.getText().trim(),
                (QueueEntry.Priority) priority.getSelectedItem());

        if (entry == null) {
            UIKit.showWarning(this, "Check-in failed. Check ID, date and status.");
        } else {
            UIKit.showSuccess(this, "Token: " + entry.getToken());
        }
    }

    private void setPriority() {
        String id = selectedId();
        if (id == null)
            return;

        JComboBox<QueueEntry.Priority> box = new JComboBox<>(QueueEntry.Priority.values());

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
        if (id != null)
            queueService.noResponse(id);
    }
}