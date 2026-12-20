package gui;

import model.*;
import service.AppointmentService;
import service.ConsultationService;
import service.PatientService;
import service.PharmacyService;
import service.QueueService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ConsultationPanel extends JPanel {

    private final ConsultationService consultationService;
    private final AppointmentService appointmentService;
    private final PatientService patientService;
    private final PharmacyService pharmacyService;
    private final QueueService queueService;

    private final String doctorId;

    private final JComboBox<Appointment> appointmentBox = new JComboBox<>();
    private final JLabel patientNameLabel = new JLabel("No patient selected");
    private final JLabel patientMetaLabel = new JLabel("Select a checked-in or in-progress appointment to begin.");
    private final JPanel allergySlot = new JPanel(new GridBagLayout());
    private final JLabel testsTotalLabel = UIKit.createBadge("Total: 0.00", UIKit.ACCENT_COLOR,
            UIKit.withAlpha(UIKit.ACCENT_COLOR, 34));

    private final JTextArea historyArea = new JTextArea();
    private final JTextArea symptomsArea = new JTextArea(4, 20);
    private final JTextArea vitalsArea = new JTextArea(4, 20);
    private final JTextArea diagnosisArea = new JTextArea(4, 20);
    private final JTextArea notesArea = new JTextArea(4, 20);
    private final JTextField feeField = new JTextField(10);

    private final DefaultListModel<PrescriptionItem> medicineModel = new DefaultListModel<>();
    private final DefaultListModel<InvoiceItem> testsModel = new DefaultListModel<>();
    private final List<PrescriptionItem> medicines = new ArrayList<>();
    private final List<InvoiceItem> testCharges = new ArrayList<>();
    private final Map<String, String> medNames = new HashMap<>();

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

        setLayout(new BorderLayout(0, 14));
        UIKit.stylePanel(this);
        setBorder(new EmptyBorder(20, 22, 18, 22));

        add(buildHeader(), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        UIKit.styleTabbedPane(tabs);
        tabs.addTab("Consultation Notes", createVisitTab());
        tabs.addTab("Medical History", createHistoryTab());
        tabs.addTab("Prescription", createPrescriptionTab());
        tabs.addTab("Lab Tests", createTestsTab());
        add(tabs, BorderLayout.CENTER);

        add(buildFooter(), BorderLayout.SOUTH);

        appointmentBox.addActionListener(e -> showPatientDetails());
        loadAppointments();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(0, 12));
        header.setOpaque(false);

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Patient Consultation");
        UIKit.styleTitle(title);
        JLabel sub = new JLabel("Record clinical notes, review history, prescribe medication, and order tests.");
        UIKit.styleSecondaryLabel(sub);
        titles.add(title);
        titles.add(Box.createVerticalStrut(3));
        titles.add(sub);

        JButton refreshBtn = new JButton("Refresh");
        UIKit.styleSecondaryButton(refreshBtn);
        refreshBtn.setIcon(UIKit.createGlyphIcon(UIKit.Glyph.REFRESH, UIKit.SECONDARY_TEXT, 14));
        refreshBtn.setIconTextGap(6);
        refreshBtn.addActionListener(e -> loadAppointments());

        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);
        titleRow.add(titles, BorderLayout.WEST);
        JPanel rw = new JPanel(new GridBagLayout());
        rw.setOpaque(false);
        rw.add(refreshBtn);
        titleRow.add(rw, BorderLayout.EAST);

        // Selection + patient banner card
        JPanel card = UIKit.createCard(new BorderLayout(16, 0));
        card.setBorder(new EmptyBorder(12, 16, 12, 16));

        JPanel selectRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        selectRow.setOpaque(false);
        JLabel apptLabel = new JLabel("Appointment");
        apptLabel.setFont(UIKit.font(12, true));
        apptLabel.setForeground(UIKit.SECONDARY_TEXT);
        UIKit.styleComboBox(appointmentBox);
        appointmentBox.setPreferredSize(new Dimension(260, 38));
        appointmentBox.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                                   boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                if (value instanceof Appointment appointment) {
                    Patient p = patientService.findById(appointment.getPatientId());
                    String name = p == null ? appointment.getPatientId() : p.getName();
                    setText(name + "  •  " + appointment.getStatus().name().replace('_', ' '));
                } else {
                    setText("No active visits today");
                }
                return this;
            }
        });
        JButton startButton = new JButton("Start Visit");
        UIKit.stylePrimaryButton(startButton);
        startButton.addActionListener(e -> startVisit());
        selectRow.add(apptLabel);
        selectRow.add(appointmentBox);
        selectRow.add(startButton);

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        patientNameLabel.setFont(UIKit.font(16, true));
        patientNameLabel.setForeground(UIKit.TEXT_COLOR);
        patientMetaLabel.setFont(UIKit.font(12, false));
        patientMetaLabel.setForeground(UIKit.SECONDARY_TEXT);
        info.add(patientNameLabel);
        info.add(Box.createVerticalStrut(2));
        info.add(patientMetaLabel);

        allergySlot.setOpaque(false);
        JPanel rightBanner = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        rightBanner.setOpaque(false);
        rightBanner.add(info);
        rightBanner.add(allergySlot);

        card.add(selectRow, BorderLayout.WEST);
        card.add(rightBanner, BorderLayout.EAST);

        header.add(titleRow, BorderLayout.NORTH);
        header.add(card, BorderLayout.CENTER);
        return header;
    }

    private JPanel buildFooter() {
        JPanel footer = UIKit.createCard(new BorderLayout(12, 0));
        footer.setBorder(new EmptyBorder(12, 18, 12, 18));

        JLabel tip = new JLabel("Complete Visit saves consultation notes, prescription, tests, and creates the invoice.");
        UIKit.styleSecondaryLabel(tip);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        JLabel feeLabel = new JLabel("Consultation Fee");
        feeLabel.setFont(UIKit.font(12, true));
        feeLabel.setForeground(UIKit.SECONDARY_TEXT);
        UIKit.styleTextField(feeField);
        feeField.setPreferredSize(new Dimension(115, 38));

        JButton completeButton = new JButton("Complete Visit");
        UIKit.stylePrimaryButton(completeButton);
        completeButton.setIcon(UIKit.createGlyphIcon(UIKit.Glyph.CHECK, Color.WHITE, 15));
        completeButton.setIconTextGap(6);
        completeButton.addActionListener(e -> completeVisit());

        actions.add(feeLabel);
        actions.add(feeField);
        actions.add(completeButton);

        footer.add(tip, BorderLayout.WEST);
        footer.add(actions, BorderLayout.EAST);
        return footer;
    }

    private JPanel createVisitTab() {
        JPanel grid = new JPanel(new GridLayout(2, 2, 14, 14));
        grid.setOpaque(false);

        UIKit.styleTextArea(symptomsArea);
        UIKit.styleTextArea(vitalsArea);
        UIKit.styleTextArea(diagnosisArea);
        UIKit.styleTextArea(notesArea);

        grid.add(createAreaCard("Symptoms", "Chief complaints & duration", symptomsArea));
        grid.add(createAreaCard("Vitals", "BP, HR, temperature, SpO2", vitalsArea));
        grid.add(createAreaCard("Diagnosis", "Primary clinical assessment", diagnosisArea));
        grid.add(createAreaCard("Clinical Notes", "Follow-up plan & advice", notesArea));
        return grid;
    }

    private JPanel createAreaCard(String title, String subtitle, JTextArea area) {
        JPanel panel = UIKit.createCard(new BorderLayout(0, 8));
        panel.setBorder(new EmptyBorder(14, 16, 14, 16));

        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        JLabel label = new JLabel(title);
        label.setFont(UIKit.font(14, true));
        label.setForeground(UIKit.TEXT_COLOR);
        JLabel sub = new JLabel(subtitle);
        sub.setFont(UIKit.font(11, false));
        sub.setForeground(UIKit.SECONDARY_TEXT);
        head.add(label);
        head.add(sub);

        JScrollPane scroll = new JScrollPane(area);
        UIKit.styleScrollPane(scroll);
        panel.add(head, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createHistoryTab() {
        JPanel panel = UIKit.createCard(new BorderLayout(0, 10));
        JLabel title = new JLabel("Previous Consultations");
        UIKit.styleHeading(title);

        UIKit.styleTextArea(historyArea);
        historyArea.setEditable(false);
        JScrollPane scroll = new JScrollPane(historyArea);
        UIKit.styleScrollPane(scroll);

        panel.add(title, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createPrescriptionTab() {
        JPanel panel = UIKit.createCard(new BorderLayout(0, 12));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel heading = new JLabel("Prescription Items");
        UIKit.styleHeading(heading);
        JButton addButton = new JButton("Add Medication");
        UIKit.stylePrimaryButton(addButton);
        addButton.setIcon(UIKit.createGlyphIcon(UIKit.Glyph.PLUS, Color.WHITE, 14));
        addButton.setIconTextGap(6);
        JButton removeButton = new JButton("Remove Selected");
        UIKit.styleSecondaryButton(removeButton);
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        btns.add(removeButton);
        btns.add(addButton);
        top.add(heading, BorderLayout.WEST);
        top.add(btns, BorderLayout.EAST);

        JList<PrescriptionItem> list = new JList<>(medicineModel);
        UIKit.styleList(list);
        list.setFixedCellHeight(48);
        list.setCellRenderer((l, item, index, selected, focus) -> {
            JPanel row = new JPanel(new BorderLayout(10, 0));
            row.setOpaque(true);
            row.setBackground(selected ? new Color(37, 99, 235, 165)
                    : index % 2 == 0 ? UIKit.SURFACE_COLOR : new Color(0x1C2B42));
            row.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0x24344D)),
                    new EmptyBorder(6, 14, 6, 14)));
            String mName = medNames.getOrDefault(item.getMedicationId(), item.getMedicationId());
            JLabel name = new JLabel(mName + "   •   " + item.getDosage() + "   •   " + item.getFrequency());
            name.setFont(UIKit.font(13, true));
            name.setForeground(selected ? Color.WHITE : UIKit.TEXT_COLOR);
            JLabel sub = new JLabel("Duration: " + item.getDuration()
                    + (item.getInstructions() == null || item.getInstructions().isBlank() ? "" : "   |   " + item.getInstructions()));
            sub.setFont(UIKit.font(11, false));
            sub.setForeground(selected ? new Color(0xE2E8F0) : UIKit.SECONDARY_TEXT);
            JPanel col = new JPanel();
            col.setOpaque(false);
            col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
            col.add(name);
            col.add(sub);
            row.add(col, BorderLayout.CENTER);
            row.add(UIKit.createBadge("Qty: " + item.getQuantity(), UIKit.ACCENT_COLOR,
                    UIKit.withAlpha(UIKit.ACCENT_COLOR, 36)), BorderLayout.EAST);
            return row;
        });

        addButton.addActionListener(e -> addMedication());
        removeButton.addActionListener(e -> {
            int index = list.getSelectedIndex();
            if (index >= 0) {
                medicines.remove(index);
                medicineModel.remove(index);
            }
        });

        JScrollPane scroll = new JScrollPane(list);
        UIKit.styleScrollPane(scroll);
        panel.add(top, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private void addMedication() {
        JComboBox<Medication> medicationBox = new JComboBox<>();
        for (Medication medication : pharmacyService.inventory()) {
            medicationBox.addItem(medication);
            medNames.put(medication.getId(), medication.getName());
        }
        UIKit.styleComboBox(medicationBox);
        medicationBox.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                                   boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                if (value instanceof Medication medication) {
                    setText(medication.getName() + "  (Stock: " + medication.getStock() + ")");
                }
                return this;
            }
        });

        JTextField quantity = new JTextField("1");
        JTextField dosage = new JTextField();
        JTextField frequency = new JTextField();
        JTextField duration = new JTextField();
        JTextField instructions = new JTextField();
        for (JTextField f : new JTextField[]{quantity, dosage, frequency, duration, instructions}) UIKit.styleTextField(f);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        g.gridx = 0;
        Object[][] rows = {
                {"Medication", medicationBox},
                {"Quantity", quantity},
                {"Dosage (e.g. 500mg)", dosage},
                {"Frequency (e.g. Twice daily)", frequency},
                {"Duration (e.g. 5 days)", duration},
                {"Instructions (optional)", instructions}
        };
        for (int i = 0; i < rows.length; i++) {
            g.gridy = i * 2; g.insets = new Insets(4, 0, 2, 0);
            JLabel l = new JLabel((String) rows[i][0]);
            l.setFont(UIKit.font(12, true)); l.setForeground(UIKit.SECONDARY_TEXT);
            form.add(l, g);
            g.gridy = i * 2 + 1; g.insets = new Insets(0, 0, 6, 0);
            form.add((Component) rows[i][1], g);
        }

        if (!UIKit.showFormDialog(this, "Add Medication", "Add a medication item to this prescription.", form, "Add Medication")) {
            return;
        }
        try {
            Medication medication = (Medication) medicationBox.getSelectedItem();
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
            UIKit.showError(this, "Check the medication details. " + e.getMessage());
        }
    }

    private JPanel createTestsTab() {
        JPanel panel = UIKit.createCard(new BorderLayout(0, 12));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        JLabel heading = new JLabel("Ordered Lab Tests & Services");
        UIKit.styleHeading(heading);
        left.add(heading);
        left.add(testsTotalLabel);

        JButton addButton = new JButton("Add Test");
        UIKit.stylePrimaryButton(addButton);
        addButton.setIcon(UIKit.createGlyphIcon(UIKit.Glyph.PLUS, Color.WHITE, 14));
        addButton.setIconTextGap(6);
        JButton removeButton = new JButton("Remove Selected");
        UIKit.styleSecondaryButton(removeButton);
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        btns.add(removeButton);
        btns.add(addButton);
        top.add(left, BorderLayout.WEST);
        top.add(btns, BorderLayout.EAST);

        JList<InvoiceItem> list = new JList<>(testsModel);
        UIKit.styleList(list);
        list.setFixedCellHeight(42);
        list.setCellRenderer((l, item, index, selected, focus) -> {
            JPanel row = new JPanel(new BorderLayout(10, 0));
            row.setOpaque(true);
            row.setBackground(selected ? new Color(37, 99, 235, 165)
                    : index % 2 == 0 ? UIKit.SURFACE_COLOR : new Color(0x1C2B42));
            row.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0x24344D)),
                    new EmptyBorder(6, 14, 6, 14)));
            JLabel desc = new JLabel(item.getDescription());
            desc.setFont(UIKit.font(13, true));
            desc.setForeground(selected ? Color.WHITE : UIKit.TEXT_COLOR);
            JLabel price = new JLabel(item.amount().toPlainString());
            price.setFont(UIKit.font(13, true));
            price.setForeground(selected ? Color.WHITE : UIKit.ACCENT_COLOR);
            row.add(desc, BorderLayout.CENTER);
            row.add(price, BorderLayout.EAST);
            return row;
        });

        addButton.addActionListener(e -> addTest());
        removeButton.addActionListener(e -> {
            int index = list.getSelectedIndex();
            if (index >= 0) {
                testCharges.remove(index);
                testsModel.remove(index);
                updateTestsTotal();
            }
        });

        JScrollPane scroll = new JScrollPane(list);
        UIKit.styleScrollPane(scroll);
        panel.add(top, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private void updateTestsTotal() {
        BigDecimal total = testCharges.stream().map(InvoiceItem::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        testsTotalLabel.setText("Total: " + total.toPlainString());
    }

    private void addTest() {
        JTextField name = new JTextField(20);
        JTextField price = new JTextField(12);
        UIKit.styleTextField(name);
        UIKit.styleTextField(price);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        g.gridx = 0;

        g.gridy = 0; g.insets = new Insets(4, 0, 2, 0);
        JLabel l1 = new JLabel("Test or service name");
        l1.setFont(UIKit.font(12, true)); l1.setForeground(UIKit.SECONDARY_TEXT);
        form.add(l1, g);
        g.gridy = 1; g.insets = new Insets(0, 0, 10, 0);
        form.add(name, g);

        g.gridy = 2; g.insets = new Insets(4, 0, 2, 0);
        JLabel l2 = new JLabel("Price");
        l2.setFont(UIKit.font(12, true)); l2.setForeground(UIKit.SECONDARY_TEXT);
        form.add(l2, g);
        g.gridy = 3; g.insets = new Insets(0, 0, 4, 0);
        form.add(price, g);

        if (!UIKit.showFormDialog(this, "Add Lab Test", "Order a lab test or billable procedure.", form, "Add Test")) {
            return;
        }
        try {
            InvoiceItem item = new InvoiceItem(name.getText().trim(), 1, new BigDecimal(price.getText().trim()));
            testCharges.add(item);
            testsModel.addElement(item);
            updateTestsTotal();
        } catch (RuntimeException e) {
            UIKit.showError(this, "Check the test details. " + e.getMessage());
        }
    }

    private void loadAppointments() {
        appointmentBox.removeAllItems();
        for (Appointment appointment : appointmentService.forDoctor(doctorId)) {
            boolean validStatus = appointment.getStatus() == AppointmentStatus.CHECKED_IN
                    || appointment.getStatus() == AppointmentStatus.IN_PROGRESS;
            boolean today = appointment.getStartTime() != null
                    && appointment.getStartTime().toLocalDate().equals(LocalDate.now());
            if (validStatus && today) {
                appointmentBox.addItem(appointment);
            }
        }
        showPatientDetails();
    }

    private void showPatientDetails() {
        Appointment appointment = (Appointment) appointmentBox.getSelectedItem();
        historyArea.setText("");

        if (appointment == null) {
            patientNameLabel.setText("No patient selected");
            patientMetaLabel.setText("No checked-in or in-progress appointments for today.");
            allergySlot.removeAll();
            allergySlot.revalidate();
            allergySlot.repaint();
            return;
        }

        Patient patient = patientService.findById(appointment.getPatientId());
        if (patient == null) {
            patientNameLabel.setText("Patient not found");
            patientMetaLabel.setText("ID: " + appointment.getPatientId());
            allergySlot.removeAll();
            allergySlot.revalidate();
            allergySlot.repaint();
            return;
        }

        patientNameLabel.setText(patient.getName());
        patientMetaLabel.setText(patient.getId() + "  •  Age " + patient.getAge() + "  •  " + patient.getPhone());
        boolean hasAllergy = patient.getAllergies() != null && !patient.getAllergies().isBlank();
        Color ac = hasAllergy ? UIKit.ERROR_COLOR : UIKit.SUCCESS_COLOR;
        allergySlot.removeAll();
        allergySlot.add(UIKit.createBadge(hasAllergy ? "Allergies: " + patient.getAllergies() : "No allergies",
                ac, UIKit.withAlpha(ac, 38)));
        allergySlot.revalidate();
        allergySlot.repaint();

        for (Consultation consultation : consultationService.history(patient.getId())) {
            historyArea.append(
                    "Date: " + consultation.getDate()
                            + "\nDiagnosis: " + consultation.getDiagnosis()
                            + "\nNotes: " + consultation.getNotes()
                            + "\n────────────────────────────────────\n\n");
        }
        if (historyArea.getText().isBlank()) {
            historyArea.setText("No previous consultations recorded for this patient.");
        }
    }

    private QueueEntry findQueueEntry(String appointmentId) {
        for (QueueEntry entry : queueService.getAllEntries()) {
            if (entry.getAppointmentId().equals(appointmentId)) return entry;
        }
        return null;
    }

    private void startVisit() {
        Appointment appointment = (Appointment) appointmentBox.getSelectedItem();
        if (appointment == null) {
            UIKit.showWarning(this, "Select an appointment first.");
            return;
        }
        QueueEntry entry = findQueueEntry(appointment.getId());
        if (entry == null || entry.getStatus() != QueueEntry.Status.CALLED) {
            UIKit.showWarning(this, "Call the patient from the queue first.");
            return;
        }
        try {
            consultationService.start(appointment.getId());
            QueueEntry updated = queueService.startConsultation(entry.getId());
            if (updated == null) {
                UIKit.showWarning(this, "Visit started, but the queue needs updating.");
            }
            loadAppointments();
        } catch (RuntimeException e) {
            UIKit.showError(this, e.getMessage());
        }
    }

    private void completeVisit() {
        Appointment appointment = (Appointment) appointmentBox.getSelectedItem();
        if (appointment == null) {
            UIKit.showWarning(this, "Select an appointment first.");
            return;
        }
        if (appointment.getStatus() != AppointmentStatus.IN_PROGRESS) {
            UIKit.showWarning(this, "Start the visit first.");
            return;
        }
        QueueEntry entry = findQueueEntry(appointment.getId());
        if (entry == null || entry.getStatus() != QueueEntry.Status.IN_PROGRESS) {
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
            BigDecimal fee = new BigDecimal(feeField.getText().trim());
            consultationService.completeVisit(consultation, prescription, fee, testCharges);

            try {
                if (queueService.completeQueueEntry(entry.getId()) == null) {
                    UIKit.showWarning(this, "Visit saved. Please update the queue entry.");
                }
            } catch (RuntimeException e) {
                UIKit.showWarning(this, "Visit saved. Queue update failed.");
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
        updateTestsTotal();
    }
}