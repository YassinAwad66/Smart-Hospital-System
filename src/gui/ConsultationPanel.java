package gui;

import service.ConsultationService;
import service.AppointmentService;
import service.PatientService;
import service.PharmacyService;
import service.QueueService;

import model.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ConsultationPanel extends JPanel {

    private final ConsultationService consultationService;
    private final AppointmentService appointmentService;
    private final PatientService patientService;
    private final PharmacyService pharmacyService;
    private final QueueService queueService;

    private final String doctorId;

    private final JComboBox<Appointment> appointmentBox =
            new JComboBox<>();

    private final JLabel patientInfo = new JLabel("Select a patient");

    private final JTextArea historyArea = new JTextArea();
    private final JTextArea symptomsArea = new JTextArea(3, 20);
    private final JTextArea vitalsArea = new JTextArea(2, 20);
    private final JTextArea diagnosisArea = new JTextArea(3, 20);
    private final JTextArea notesArea = new JTextArea(3, 20);

    private final JTextField feeField = new JTextField(10);

    private final DefaultListModel<PrescriptionItem> medicineModel =
            new DefaultListModel<>();

    private final DefaultListModel<InvoiceItem> testsModel =
            new DefaultListModel<>();

    private final List<PrescriptionItem> medicines =
            new ArrayList<>();

    private final List<InvoiceItem> testCharges =
            new ArrayList<>();

    public ConsultationPanel(
            ConsultationService consultationService,
            AppointmentService appointmentService,
            PatientService patientService,
            PharmacyService pharmacyService,
            QueueService queueService,
            String doctorId) {

        this.consultationService = consultationService;
        this.appointmentService = appointmentService;
        this.patientService = patientService;
        this.pharmacyService = pharmacyService;
        this.queueService = queueService;
        this.doctorId = doctorId;

        setLayout(new BorderLayout(15, 15));
        UIKit.stylePanel(this);
        setBorder(new EmptyBorder(20, 20, 20, 20));

        // Page title
        JLabel title = new JLabel("Patient Consultation");
        UIKit.styleTitle(title);

        // Appointment selection
        JPanel header = new JPanel(
                new BorderLayout(0, 12));

        UIKit.stylePanel(header);
        header.add(title, BorderLayout.NORTH);

        JPanel selection = new JPanel(
                new FlowLayout(FlowLayout.LEFT));

        UIKit.styleCard(selection);

        JLabel appointmentLabel = new JLabel("Appointment");
        UIKit.styleLabel(appointmentLabel);

        UIKit.styleComboBox(appointmentBox);

        appointmentBox.setRenderer(
                new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list,
                    Object value,
                    int index,
                    boolean selected,
                    boolean focus) {

                super.getListCellRendererComponent(
                        list, value, index, selected, focus);

                if (value instanceof Appointment appointment) {
                    setText(
                            appointment.getPatientId()
                            + " | "
                            + appointment.getStatus());
                }

                return this;
            }
        });

        JButton startButton = new JButton("Start Visit");
        UIKit.stylePrimaryButton(startButton);

        selection.add(appointmentLabel);
        selection.add(appointmentBox);
        selection.add(startButton);

        header.add(selection, BorderLayout.CENTER);

        UIKit.styleLabel(patientInfo);
        header.add(patientInfo, BorderLayout.SOUTH);

        add(header, BorderLayout.NORTH);

        // Consultation tabs
        JTabbedPane tabs = new JTabbedPane();

        tabs.setFont(UIKit.BODY_FONT);
        tabs.setBackground(UIKit.SURFACE_COLOR);
        tabs.setForeground(UIKit.TEXT_COLOR);

        tabs.addTab("Consultation", createVisitTab());
        tabs.addTab("History", createHistoryTab());
        tabs.addTab("Prescription", createPrescriptionTab());
        tabs.addTab("Tests", createTestsTab());

        add(tabs, BorderLayout.CENTER);

        // Complete visit
        JButton completeButton = new JButton("Complete Visit");
        UIKit.stylePrimaryButton(completeButton);

        JPanel footer = new JPanel(
                new FlowLayout(FlowLayout.RIGHT));

        UIKit.stylePanel(footer);

        footer.add(new JLabel(""));

        JLabel feeLabel = new JLabel("Consultation Fee");
        UIKit.styleLabel(feeLabel);
        UIKit.styleTextField(feeField);

        footer.add(feeLabel);
        footer.add(feeField);
        footer.add(completeButton);

        add(footer, BorderLayout.SOUTH);

        // Button actions
        appointmentBox.addActionListener(
                e -> showPatientDetails());

        startButton.addActionListener(
                e -> startVisit());

        completeButton.addActionListener(
                e -> completeVisit());

        loadAppointments();
    }

    private void styleTextArea(JTextArea area) {
        area.setFont(UIKit.BODY_FONT);
        area.setBackground(UIKit.SURFACE_COLOR);
        area.setForeground(UIKit.TEXT_COLOR);
        area.setCaretColor(UIKit.ACCENT_COLOR);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
    }

    private JPanel createVisitTab() {

        JPanel panel = new JPanel(
                new GridLayout(2, 2, 12, 12));

        UIKit.styleCard(panel);

        styleTextArea(symptomsArea);
        styleTextArea(vitalsArea);
        styleTextArea(diagnosisArea);
        styleTextArea(notesArea);

        panel.add(createAreaCard("Symptoms", symptomsArea));
        panel.add(createAreaCard("Vitals", vitalsArea));
        panel.add(createAreaCard("Diagnosis", diagnosisArea));
        panel.add(createAreaCard("Notes", notesArea));

        return panel;
    }

    private JPanel createAreaCard(
            String title, JTextArea area) {

        JPanel panel = new JPanel(
                new BorderLayout(0, 8));

        UIKit.styleCard(panel);

        JLabel label = new JLabel(title);
        UIKit.styleHeading(label);

        panel.add(label, BorderLayout.NORTH);
        panel.add(new JScrollPane(area), BorderLayout.CENTER);

        return panel;
    }

    private JPanel createHistoryTab() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 10));

        UIKit.styleCard(panel);

        JLabel title = new JLabel("Previous Consultations");
        UIKit.styleHeading(title);

        styleTextArea(historyArea);
        historyArea.setEditable(false);

        panel.add(title, BorderLayout.NORTH);
        panel.add(
                new JScrollPane(historyArea),
                BorderLayout.CENTER);

        return panel;
    }

    private JPanel createPrescriptionTab() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 10));

        UIKit.styleCard(panel);

        JList<PrescriptionItem> list =
                new JList<>(medicineModel);

        list.setBackground(UIKit.SURFACE_COLOR);
        list.setForeground(UIKit.TEXT_COLOR);

        list.setCellRenderer(
                new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list,
                    Object value,
                    int index,
                    boolean selected,
                    boolean focus) {

                super.getListCellRendererComponent(
                        list, value, index, selected, focus);

                if (value instanceof PrescriptionItem item) {
                    setText(item.getMedicationId()
                            + " | Qty: " + item.getQuantity()
                            + " | " + item.getDosage()
                            + " | " + item.getFrequency());
                }

                return this;
            }
        });

        JButton addButton = new JButton("Add Medication");
        UIKit.stylePrimaryButton(addButton);

        JButton removeButton = new JButton("Remove");
        UIKit.styleSecondaryButton(removeButton);

        addButton.addActionListener(e -> addMedication());

        removeButton.addActionListener(e -> {
            int index = list.getSelectedIndex();

            if (index >= 0) {
                medicines.remove(index);
                medicineModel.remove(index);
            }
        });

        JPanel buttons = new JPanel(
                new FlowLayout(FlowLayout.RIGHT));

        buttons.setOpaque(false);
        buttons.add(addButton);
        buttons.add(removeButton);

        panel.add(new JScrollPane(list), BorderLayout.CENTER);
        panel.add(buttons, BorderLayout.SOUTH);

        return panel;
    }

    private void addMedication() {

        JComboBox<Medication> medicationBox =
                new JComboBox<>();

        for (Medication medication :
                pharmacyService.inventory()) {

            medicationBox.addItem(medication);
        }

        medicationBox.setRenderer(
                new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list,
                    Object value,
                    int index,
                    boolean selected,
                    boolean focus) {

                super.getListCellRendererComponent(
                        list, value, index, selected, focus);

                if (value instanceof Medication medication) {
                    setText(medication.getName());
                }

                return this;
            }
        });

        JTextField quantity = new JTextField();
        JTextField dosage = new JTextField();
        JTextField frequency = new JTextField();
        JTextField duration = new JTextField();
        JTextField instructions = new JTextField();

        JPanel form = new JPanel(
                new GridLayout(0, 2, 8, 8));

        form.add(new JLabel("Medication"));
        form.add(medicationBox);

        form.add(new JLabel("Quantity"));
        form.add(quantity);

        form.add(new JLabel("Dosage"));
        form.add(dosage);

        form.add(new JLabel("Frequency"));
        form.add(frequency);

        form.add(new JLabel("Duration"));
        form.add(duration);

        form.add(new JLabel("Instructions"));
        form.add(instructions);

        int choice = JOptionPane.showConfirmDialog(
                this,
                form,
                "Add Medication",
                JOptionPane.OK_CANCEL_OPTION);

        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            Medication medication =
                    (Medication) medicationBox.getSelectedItem();

            if (medication == null) {
                UIKit.showError(this, "Select a medication.");
                return;
            }

            PrescriptionItem item = new PrescriptionItem(
                    medication.getId(),
                    Integer.parseInt(quantity.getText().trim()),
                    dosage.getText().trim(),
                    frequency.getText().trim(),
                    duration.getText().trim(),
                    instructions.getText().trim());

            medicines.add(item);
            medicineModel.addElement(item);

        } catch (RuntimeException e) {
            UIKit.showError(this, "Check the medication details. "
                    + e.getMessage());
        }
    }

    private JPanel createTestsTab() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 10));

        UIKit.styleCard(panel);

        JList<InvoiceItem> list = new JList<>(testsModel);

        list.setBackground(UIKit.SURFACE_COLOR);
        list.setForeground(UIKit.TEXT_COLOR);

        list.setCellRenderer(
                new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list,
                    Object value,
                    int index,
                    boolean selected,
                    boolean focus) {

                super.getListCellRendererComponent(
                        list, value, index, selected, focus);

                if (value instanceof InvoiceItem item) {
                    setText(item.getDescription()
                            + " | " + item.amount());
                }

                return this;
            }
        });

        JButton addButton = new JButton("Add Test");
        UIKit.stylePrimaryButton(addButton);

        JButton removeButton = new JButton("Remove");
        UIKit.styleSecondaryButton(removeButton);

        addButton.addActionListener(e -> addTest());

        removeButton.addActionListener(e -> {
            int index = list.getSelectedIndex();

            if (index >= 0) {
                testCharges.remove(index);
                testsModel.remove(index);
            }
        });

        JPanel buttons = new JPanel(
                new FlowLayout(FlowLayout.RIGHT));

        buttons.setOpaque(false);
        buttons.add(addButton);
        buttons.add(removeButton);

        panel.add(new JScrollPane(list), BorderLayout.CENTER);
        panel.add(buttons, BorderLayout.SOUTH);

        return panel;
    }

    private void addTest() {

        JTextField name = new JTextField();
        JTextField price = new JTextField();

        JPanel form = new JPanel(
                new GridLayout(0, 2, 8, 8));

        form.add(new JLabel("Test Name"));
        form.add(name);

        form.add(new JLabel("Price"));
        form.add(price);

        int choice = JOptionPane.showConfirmDialog(
                this,
                form,
                "Add Test",
                JOptionPane.OK_CANCEL_OPTION);

        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            InvoiceItem item = new InvoiceItem(
                    name.getText().trim(),
                    1,
                    new BigDecimal(price.getText().trim()));

            testCharges.add(item);
            testsModel.addElement(item);

        } catch (RuntimeException e) {
            UIKit.showError(this, "Check the test details. "
                    + e.getMessage());
        }
    }

    private void loadAppointments() {

        appointmentBox.removeAllItems();

        for (Appointment appointment :
                appointmentService.forDoctor(doctorId)) {

            boolean validStatus =
                    appointment.getStatus()
                            == AppointmentStatus.CHECKED_IN
                    || appointment.getStatus()
                            == AppointmentStatus.IN_PROGRESS;

            boolean today =
                    appointment.getStartTime() != null
                    && appointment.getStartTime()
                            .toLocalDate().equals(LocalDate.now());

            if (validStatus && today) {
                appointmentBox.addItem(appointment);
            }
        }

        showPatientDetails();
    }

    private void showPatientDetails() {

        Appointment appointment =
                (Appointment) appointmentBox.getSelectedItem();

        historyArea.setText("");

        if (appointment == null) {
            patientInfo.setText("No appointments available.");
            return;
        }

        Patient patient = patientService.findById(
                appointment.getPatientId());

        if (patient == null) {
            patientInfo.setText("Patient not found.");
            return;
        }

        patientInfo.setText(
                "Patient: " + patient.getName()
                + " | Allergies: " + patient.getAllergies());

        for (Consultation consultation :
                consultationService.history(patient.getId())) {

            historyArea.append(
                    "Date: " + consultation.getDate()
                    + "\nDiagnosis: "
                    + consultation.getDiagnosis()
                    + "\nNotes: "
                    + consultation.getNotes()
                    + "\n\n");
        }

        if (historyArea.getText().isBlank()) {
            historyArea.setText("No previous consultations.");
        }
    }

    private QueueEntry findQueueEntry(String appointmentId) {

        for (QueueEntry entry :
                queueService.getAllEntries()) {

            if (entry.getAppointmentId().equals(appointmentId)) {
                return entry;
            }
        }

        return null;
    }

    private void startVisit() {

        Appointment appointment =
                (Appointment) appointmentBox.getSelectedItem();

        if (appointment == null) {
            UIKit.showWarning(this, "Select an appointment first.");
            return;
        }

        QueueEntry entry = findQueueEntry(appointment.getId());

        if (entry == null
                || entry.getStatus() != QueueEntry.Status.CALLED) {
            UIKit.showWarning(this, "Call the patient from the queue first.");
            return;
        }

        try {
            consultationService.start(appointment.getId());

            QueueEntry updated =
                    queueService.startConsultation(entry.getId());

            if (updated == null) {
                UIKit.showWarning(this,
                        "Visit started, but the queue needs updating.");
            }

            loadAppointments();

        } catch (RuntimeException e) {
            UIKit.showError(this, e.getMessage());
        }
    }

    private void completeVisit() {

        Appointment appointment =
                (Appointment) appointmentBox.getSelectedItem();

        if (appointment == null) {
            UIKit.showWarning(this, "Select an appointment first.");
            return;
        }

        if (appointment.getStatus()
                != AppointmentStatus.IN_PROGRESS) {
            UIKit.showWarning(this, "Start the visit first.");
            return;
        }

        QueueEntry entry = findQueueEntry(appointment.getId());

        if (entry == null
                || entry.getStatus() != QueueEntry.Status.IN_PROGRESS) {
            UIKit.showWarning(this, "The queue entry is not in progress.");
            return;
        }

        try {
            String visitId = UUID.randomUUID().toString();

            Consultation consultation = new Consultation(
                    visitId,
                    appointment.getPatientId(),
                    appointment.getDoctorId(),
                    appointment.getId(),
                    LocalDate.now().toString(),
                    symptomsArea.getText().trim(),
                    vitalsArea.getText().trim(),
                    diagnosisArea.getText().trim(),
                    notesArea.getText().trim(),
                    testCharges.toString());

            Prescription prescription = null;

            if (!medicines.isEmpty()) {
                prescription = new Prescription(
                        UUID.randomUUID().toString(),
                        appointment.getPatientId(),
                        appointment.getDoctorId(),
                        medicines,
                        LocalDate.now(),
                        visitId);
            }

            BigDecimal fee = new BigDecimal(
                    feeField.getText().trim());

            consultationService.completeVisit(
                    consultation,
                    prescription,
                    fee,
                    testCharges);

            // The visit is saved. Now update its queue entry.
            try {
                if (queueService.completeQueueEntry(
                        entry.getId()) == null) {
                    UIKit.showWarning(this,
                            "Visit saved. Please update the queue entry.");
                }
            } catch (RuntimeException e) {
                UIKit.showWarning(this,
                        "Visit saved. Queue update failed.");
            }

            clearForm();
            loadAppointments();

            UIKit.showSuccess(this, "Visit completed.");

        } catch (NumberFormatException e) {
            UIKit.showError(this, "Enter a valid consultation fee.");

        } catch (RuntimeException e) {
            UIKit.showError(this, e.getMessage());
        }
    }

    private void clearForm() {
        symptomsArea.setText("");
        vitalsArea.setText("");
        diagnosisArea.setText("");
        notesArea.setText("");
        feeField.setText("");

        medicines.clear();
        medicineModel.clear();

        testCharges.clear();
        testsModel.clear();
    }
}