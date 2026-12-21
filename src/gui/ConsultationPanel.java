package gui;

import model.*;
import service.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public class ConsultationPanel extends JPanel {

    private final ConsultationService consultations;
    private final AppointmentService appointments;
    private final PatientService patients;
    private final PharmacyService pharmacy;
    private final QueueService queue;
    private final String doctorId;

    private final JComboBox<Appointment> visits = new JComboBox<>();
    private final JLabel patient = new JLabel("No patient selected");
    private final JTextArea history = new JTextArea();
    private final JTextArea symptoms = new JTextArea();
    private final JTextArea vitals = new JTextArea();
    private final JTextArea diagnosis = new JTextArea();
    private final JTextArea notes = new JTextArea();
    private final JTextField fee = new JTextField(8);

    private final DefaultListModel<PrescriptionItem> medicines = new DefaultListModel<>();
    private final DefaultListModel<InvoiceItem> tests = new DefaultListModel<>();

    private String currentId;
    private boolean loading;

    public ConsultationPanel(ConsultationService consultations,
            AppointmentService appointments,
            PatientService patients,
            PharmacyService pharmacy,
            QueueService queue, String doctorId) {

        this.consultations = consultations;
        this.appointments = appointments;
        this.patients = patients;
        this.pharmacy = pharmacy;
        this.queue = queue;
        this.doctorId = doctorId;

        setLayout(new BorderLayout(10, 14));
        setBorder(new EmptyBorder(20, 22, 18, 22));
        UIKit.stylePanel(this);

        add(header(), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        UIKit.styleTabbedPane(tabs);
        tabs.addTab("Notes", notesPanel());
        tabs.addTab("History", new JScrollPane(history));
        tabs.addTab("Prescription", listPanel(medicines, this::addMedicine));
        tabs.addTab("Lab Tests", listPanel(tests, this::addTest));
        add(tabs, BorderLayout.CENTER);

        JPanel footer = UIKit.createCard(new FlowLayout(FlowLayout.RIGHT));
        footer.add(new JLabel("Consultation Fee"));
        footer.add(fee);
        footer.add(button("Complete Visit", this::completeVisit));
        add(footer, BorderLayout.SOUTH);

        visits.addActionListener(e -> {
            if (!loading)
                showPatient();
        });

        loadVisits();
    }

    private JPanel header() {
        JPanel panel = UIKit.createCard(new BorderLayout(10, 10));

        JLabel title = new JLabel("Patient Consultation");
        UIKit.styleTitle(title);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controls.setOpaque(false);

        UIKit.styleComboBox(visits);
        visits.setPreferredSize(new Dimension(240, 36));

        visits.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index,
                    boolean selected, boolean focus) {

                super.getListCellRendererComponent(
                        list, value, index, selected, focus);

                if (value instanceof Appointment a) {
                    setText(a.getPatientId() + " | " + a.getStatus());
                }
                return this;
            }
        });

        controls.add(visits);
        controls.add(button("Start Visit", this::startVisit));
        controls.add(button("Refresh", this::loadVisits));

        panel.add(title, BorderLayout.NORTH);
        panel.add(controls, BorderLayout.CENTER);
        panel.add(patient, BorderLayout.SOUTH);
        return panel;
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

    private JPanel notesPanel() {
        JPanel panel = new JPanel(new GridLayout(2, 2, 10, 10));
        panel.setOpaque(false);

        String[] titles = { "Symptoms", "Vitals", "Diagnosis", "Clinical Notes" };
        JTextArea[] areas = { symptoms, vitals, diagnosis, notes };

        for (int i = 0; i < areas.length; i++) {
            UIKit.styleTextArea(areas[i]);

            JPanel card = UIKit.createCard(new BorderLayout(0, 8));
            card.setBorder(new EmptyBorder(10, 12, 10, 12));
            card.add(new JLabel(titles[i]), BorderLayout.NORTH);
            card.add(new JScrollPane(areas[i]), BorderLayout.CENTER);
            panel.add(card);
        }

        UIKit.styleTextArea(history);
        history.setEditable(false);
        UIKit.styleTextField(fee);
        return panel;
    }

    private <T> JPanel listPanel(DefaultListModel<T> model, Runnable add) {
        JPanel panel = UIKit.createCard(new BorderLayout(8, 8));
        JList<T> list = new JList<>(model);
        UIKit.styleList(list);

        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> l, Object value, int index,
                    boolean selected, boolean focus) {

                super.getListCellRendererComponent(
                        l, value, index, selected, focus);

                if (value instanceof InvoiceItem item) {
                    setText(item.getDescription() + " | " + item.amount());
                } else if (value instanceof PrescriptionItem item) {
                    setText(item.getMedicationId() + " | "
                            + item.getDosage() + " | " + item.getFrequency()
                            + " | " + item.getDuration()
                            + " | Qty: " + item.getQuantity()
                            + " | " + item.getInstructions());
                }

                return this;
            }
        });

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(button("Add", add));
        actions.add(button("Remove", () -> {
            int index = list.getSelectedIndex();
            if (index >= 0)
                model.remove(index);
        }));

        panel.add(new JScrollPane(list), BorderLayout.CENTER);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private boolean form(String title, JComponent... fields) {
        JPanel panel = new JPanel(new GridLayout(0, 1, 5, 5));

        for (int i = 0; i < fields.length; i += 2) {
            panel.add(fields[i]);
            panel.add(fields[i + 1]);
        }

        return UIKit.showFormDialog(this, title, "", panel, "Add");
    }

    private void addMedicine() {
        JComboBox<Medication> box = new JComboBox<>();
        pharmacy.inventory().forEach(box::addItem);
        UIKit.styleComboBox(box);
        box.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean selected, boolean focused) {
                super.getListCellRendererComponent(list, value, index, selected, focused);
                setText(value instanceof Medication medication ? medication.getName() : "");
                return this;
            }
        });

        JTextField qty = new JTextField("1");
        JTextField dose = new JTextField();
        JTextField frequency = new JTextField();
        JTextField duration = new JTextField();
        JTextField instructions = new JTextField();

        if (!form("Add Medication",
                new JLabel("Medication"), box,
                new JLabel("Quantity"), qty,
                new JLabel("Dosage"), dose,
                new JLabel("Frequency"), frequency,
                new JLabel("Duration"), duration,
                new JLabel("Instructions"), instructions))
            return;

        Medication med = (Medication) box.getSelectedItem();
        if (med == null) {
            UIKit.showWarning(this, "Select a medication.");
            return;
        }

        medicines.addElement(new PrescriptionItem(
                med.getId(), Integer.parseInt(qty.getText().trim()),
                dose.getText().trim(), frequency.getText().trim(),
                duration.getText().trim(), instructions.getText().trim()));
    }

    private void addTest() {
        JTextField name = new JTextField();
        JTextField price = new JTextField();

        if (!form("Add Test",
                new JLabel("Test name"), name,
                new JLabel("Price"), price))
            return;

        tests.addElement(new InvoiceItem(
                name.getText().trim(), 1,
                new BigDecimal(price.getText().trim())));
    }

    private void loadVisits() {
        loading = true;
        try {
            visits.removeAllItems();

            for (Appointment a : appointments.forDoctor(doctorId)) {
                boolean active = a.getStatus() == AppointmentStatus.CHECKED_IN
                        || a.getStatus() == AppointmentStatus.IN_PROGRESS;

                if (active && a.getStartTime() != null
                        && a.getStartTime().toLocalDate().equals(LocalDate.now())) {
                    visits.addItem(a);
                    if (Objects.equals(a.getId(), currentId)) {
                        visits.setSelectedItem(a);
                    }
                }
            }
        } finally {
            loading = false;
        }

        showPatient();
    }

    private void showPatient() {
        Appointment a = (Appointment) visits.getSelectedItem();
        String id = a == null ? null : a.getId();

        if (!Objects.equals(currentId, id)) {
            clearForm();
            currentId = id;
        }

        history.setText("");
        if (a == null) {
            patient.setText("No patient selected");
            return;
        }

        Patient p = patients.findById(a.getPatientId());
        if (p == null) {
            patient.setText("Patient not found");
            return;
        }

        patient.setText(p.getName() + " | Age: " + p.getAge()
                + " | Allergies: " + p.getAllergies());

        for (Consultation c : consultations.history(p.getId())) {
            history.append(c.getDate() + "\n"
                    + c.getDiagnosis() + "\n"
                    + c.getNotes() + "\n\n");
        }

        if (history.getText().isBlank()) {
            history.setText("No previous consultations.");
        }
    }

    private QueueEntry findEntry(String appointmentId) {
        return queue.getAllEntries().stream()
                .filter(e -> Objects.equals(e.getAppointmentId(), appointmentId))
                .findFirst().orElse(null);
    }

    private void startVisit() {

        // Get the selected appointment
        Appointment a = (Appointment) visits.getSelectedItem();

        if (a == null) {
            return;
        }

        // Find the queue entry for this appointment
        QueueEntry entry = findEntry(a.getId());

        // Make sure the patient has been called
        if (entry == null
                || entry.getStatus() != QueueEntry.Status.CALLED) {

            UIKit.showWarning(this, "Call the patient first.");
            return;
        }

        // Check that the appointment is checked in
        if (a.getStatus() != AppointmentStatus.CHECKED_IN) {

            UIKit.showWarning(
                    this,
                    "Appointment must be checked in.");
            return;
        }

        try {

            // Start the consultation
            consultations.start(a.getId());

            // Update the queue entry to IN_PROGRESS
            if (queue.startConsultation(entry.getId()) == null) {

                UIKit.showWarning(
                        this,
                        "Visit started. Queue update needed.");

                loadVisits();
                return;
            }

        } catch (RuntimeException ex) {

            // Display any error that occurred
            UIKit.showError(this, ex.getMessage());
        }

        // Refresh the visits list
        loadVisits();
    }

    private void completeVisit() {
        Appointment a = (Appointment) visits.getSelectedItem();
        if (a == null)
            return;

        QueueEntry entry = findEntry(a.getId());

        if (a.getStatus() != AppointmentStatus.IN_PROGRESS
                || entry == null
                || entry.getStatus() != QueueEntry.Status.IN_PROGRESS) {
            UIKit.showWarning(this, "Start the visit first.");
            return;
        }

        String id = consultations.nextConsultationId();
        List<InvoiceItem> charges = new ArrayList<>();
        List<PrescriptionItem> meds = new ArrayList<>();

        for (int i = 0; i < tests.size(); i++)
            charges.add(tests.get(i));
        for (int i = 0; i < medicines.size(); i++)
            meds.add(medicines.get(i));

        String testNames = charges.stream()
                .map(InvoiceItem::getDescription)
                .collect(Collectors.joining(", "));

        Consultation c = new Consultation(
                id, a.getPatientId(), a.getDoctorId(), a.getId(),
                LocalDate.now().toString(),
                symptoms.getText().trim(), vitals.getText().trim(),
                diagnosis.getText().trim(), notes.getText().trim(), testNames);

        Prescription rx = meds.isEmpty() ? null : new Prescription(
                consultations.nextPrescriptionId(), a.getPatientId(),
                a.getDoctorId(), meds, LocalDate.now(), id);

        consultations.completeVisit(c, rx,
                new BigDecimal(fee.getText().trim()), charges);

        clearForm();

        try {
            if (queue.completeQueueEntry(entry.getId()) == null) {
                UIKit.showWarning(this, "Visit saved. Queue update needed.");
            }
        } catch (RuntimeException ex) {
            UIKit.showWarning(this, "Visit saved. Queue update failed.");
        }

        loadVisits();
    }

    private void clearForm() {
        for (JTextArea area : new JTextArea[] { symptoms, vitals, diagnosis, notes }) {
            area.setText("");
        }

        fee.setText("");
        medicines.clear();
        tests.clear();
    }
}