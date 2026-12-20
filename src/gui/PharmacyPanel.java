package gui;

import model.Medication;
import model.Prescription;
import model.PrescriptionItem;
import service.PharmacyService;
import validation.Validator;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static gui.PharmacyBillingUi.*;

public final class PharmacyPanel extends JPanel {
    private final PharmacyService service;
    private final JLabel queueCount = label("0", 26, true, INK);
    private final JLabel inventoryCount = label("0", 26, true, INK);
    private final JLabel lowCount = label("0", 26, true, WARNING);
    private final JLabel selected = label("Select a prescription", 17, true, INK);
    private final JLabel visit = label("—", 13, true, INK);
    private final JLabel doctor = label("—", 13, true, INK);
    private final JLabel issued = label("—", 13, true, INK);
    private final JLabel progressTitle = label("Dispensing progress", 13, true, LIGHT_INK);
    private final JLabel progressValue = label("—", 12, true, LIGHT_MUTED);
    private final JProgressBar dispensingProgress = progress();
    private final JLabel feedback = label(" ", 12, true, PRIMARY);
    private final JTextField queueSearch = field(15);
    private final JTextField inventorySearch = field(18);
    private final JCheckBox lowOnly = new JCheckBox("Low stock only");
    private final JTable queue = table("No matching prescriptions", "Prescription", "Patient", "Status");
    private final JTable lines = table("No medication lines", "Medication", "Dosage", "Frequency", "Duration", "Left", "In stock");
    private final JTable inventoryTable = table("No matching medications", "ID", "Medication", "Category", "Stock", "Status");
    private final JButton dispense = button("Dispense medication", true);
    private final JButton reject = button("Reject", false);
    private final JButton link = button("Link visit", false);
    private final JButton stock = button("Add stock", true);
    private final JLabel medicationTitle = label("Select a medication", 21, true, INK);
    private final JLabel medicationMeta = label("—", 13, false, MUTED);
    private final JLabel medicationStock = label("—", 18, true, INK);
    private final JLabel medicationReorder = label("—", 18, true, INK);
    private final JLabel medicationPrice = label("—", 18, true, INK);
    private final JLabel medicationStatus = label("—", 13, true, INK);
    private List<Prescription> prescriptions = List.of();
    private List<Medication> medications = List.of();
    private Map<String, Medication> byId = Map.of();

    public PharmacyPanel(PharmacyService service) {
        this.service = service;
        page(this);
        JPanel top = flat(new BorderLayout(0, 17));
        top.add(header("Pharmacy", "Review prescriptions and manage medication inventory."), BorderLayout.NORTH);
        top.add(overview(metric("Open prescriptions", queueCount, Glyph.CAPSULE, false),
                metric("Inventory items", inventoryCount, Glyph.BOX, false),
                metric("At reorder level", lowCount, Glyph.ALERT, true)), BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        JTabbedPane tabs = tabs();
        tabs.addTab("Prescriptions", queueWorkspace());
        tabs.addTab("Inventory", inventoryWorkspace());
        add(tabs, BorderLayout.CENTER);
        add(feedback, BorderLayout.SOUTH);

        watch(queueSearch, () -> {
            filter(queue, queueSearch.getText(), 0, 1, 2);
            if (queue.getSelectedRow() < 0) select(queue, null);
            showPrescription();
        });
        watch(inventorySearch, this::renderInventory);
        lowOnly.addActionListener(event -> renderInventory());
        queue.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) showPrescription();
        });
        inventoryTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) showMedication();
        });
        dispense.addActionListener(event -> runAction(this, this::dispense));
        reject.addActionListener(event -> runAction(this, this::reject));
        link.addActionListener(event -> runAction(this, this::link));
        stock.addActionListener(event -> runAction(this, this::addStock));
        runAction(this, this::refresh);
    }

    private JPanel queueWorkspace() {
        JPanel list = flat(new BorderLayout(0, 12));
        JPanel listTop = new JPanel(new BorderLayout(0, 8));
        listTop.setOpaque(false);
        listTop.add(label("Prescription queue", 16, true, INK), BorderLayout.NORTH);
        JLabel searchLabel = label("Search ID or patient", 12, false, MUTED);
        searchLabel.setLabelFor(queueSearch);
        JPanel search = new JPanel(new BorderLayout(0, 4));
        search.setOpaque(false);
        search.add(searchLabel, BorderLayout.NORTH);
        search.add(queueSearch, BorderLayout.CENTER);
        listTop.add(search, BorderLayout.SOUTH);
        list.add(listTop, BorderLayout.NORTH);
        list.add(scroll(queue, 240), BorderLayout.CENTER);
        widths(queue, 112, 100, 80);

        JPanel prescription = flat(new BorderLayout(0, 12));
        JPanel title = stack();
        title.add(selected);
        title.add(Box.createVerticalStrut(10));
        JPanel metadata = facts();
        metadata.add(fact("Visit", visit));
        metadata.add(fact("Doctor", doctor));
        metadata.add(fact("Issued on", issued));
        title.add(metadata);
        title.add(Box.createVerticalStrut(10));
        title.add(activityBand(progressTitle, progressValue, dispensingProgress));
        prescription.add(title, BorderLayout.NORTH);
        widths(lines, 170, 91, 82, 65, 39, 62);
        prescription.add(scroll(lines, 200), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        actions.setOpaque(false);
        actions.add(reject);
        actions.add(link);
        actions.add(dispense);
        prescription.add(actions, BorderLayout.SOUTH);

        return split(list, prescription, 330);
    }

    private JPanel inventoryWorkspace() {
        JPanel list = flat(new BorderLayout(0, 12));
        JPanel filters = stack();
        filters.add(label("Medication inventory", 16, true, INK));
        filters.add(Box.createVerticalStrut(8));
        JLabel searchLabel = label("Search ID, name or category", 12, false, MUTED);
        searchLabel.setLabelFor(inventorySearch);
        filters.add(searchLabel);
        filters.add(Box.createVerticalStrut(4));
        JPanel searchBox = flat(new BorderLayout());
        searchBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        searchBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, inventorySearch.getPreferredSize().height));
        searchBox.add(inventorySearch);
        filters.add(searchBox);
        filters.add(Box.createVerticalStrut(4));
        UIKit.styleCheckBox(lowOnly);
        lowOnly.setForeground(INK);
        filters.add(lowOnly);
        list.add(filters, BorderLayout.NORTH);
        widths(inventoryTable, 75, 155, 90, 48, 112);
        list.add(scroll(inventoryTable, 320), BorderLayout.CENTER);
        JPanel inventoryActions = flat(new FlowLayout(FlowLayout.LEADING, 0, 0));
        JButton addMedication = button("Add medication", false);
        addMedication.addActionListener(event -> runAction(this, this::addMedication));
        inventoryActions.add(addMedication);
        list.add(inventoryActions, BorderLayout.SOUTH);

        JPanel details = flat(new BorderLayout(0, 13));
        JPanel fields = stack();
        fields.add(label("Stock details", 12, true, MUTED));
        fields.add(Box.createVerticalStrut(7));
        fields.add(medicationTitle);
        fields.add(Box.createVerticalStrut(6));
        fields.add(medicationMeta);
        fields.add(Box.createVerticalStrut(16));
        JPanel amounts = facts();
        amounts.add(fact("In stock", medicationStock));
        amounts.add(fact("Reorder level", medicationReorder));
        amounts.add(fact("Unit price", medicationPrice));
        fields.add(amounts);
        fields.add(Box.createVerticalStrut(14));
        fields.add(medicationStatus);
        details.add(fields, BorderLayout.NORTH);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        actions.setOpaque(false);
        actions.add(stock);
        details.add(actions, BorderLayout.SOUTH);
        return split(list, details, 540);
    }

    public void refresh() {
        String id = selectedId(queue);
        prescriptions = service.pending();
        medications = service.inventory();
        byId = medications.stream().collect(Collectors.toMap(Medication::getId, Function.identity()));
        queueCount.setText(Integer.toString(prescriptions.size()));
        inventoryCount.setText(Integer.toString(medications.size()));
        lowCount.setText(Long.toString(medications.stream().filter(Medication::isLowStock).count()));
        rows(queue, prescriptions.stream().map(rx -> new Object[]{
                rx.getId(), rx.getPatientId(),
                rx.getStatus() == Prescription.Status.PENDING ? "Pending" : "Partial"
        }).toArray(Object[][]::new));
        filter(queue, queueSearch.getText(), 0, 1, 2);
        select(queue, id);
        showPrescription();
        renderInventory();
    }

    private void renderInventory() {
        String id = selectedId(inventoryTable);
        rows(inventoryTable, medications.stream()
                .filter(medication -> !lowOnly.isSelected() || medication.isLowStock())
                .map(medication -> new Object[]{medication.getId(), medication.getName(), medication.getCategory(),
                        medication.getStock(),
                        medication.getStock() == 0 ? "Out of stock" : medication.isLowStock() ? "Low stock" : "In stock"})
                .toArray(Object[][]::new));
        filter(inventoryTable, inventorySearch.getText(), 0, 1, 2);
        select(inventoryTable, id);
        showMedication();
    }

    private void showMedication() {
        String id = selectedId(inventoryTable);
        Medication medication = id == null ? null : byId.get(id);
        stock.setEnabled(medication != null);
        if (medication == null) {
            medicationTitle.setText("Select a medication");
            medicationMeta.setText("—");
            medicationStock.setText("—");
            medicationReorder.setText("—");
            medicationPrice.setText("—");
            medicationStatus.setText("—");
            return;
        }
        medicationTitle.setText(medication.getName());
        medicationMeta.setText(medication.getId() + "   ·   " + medication.getCategory());
        medicationStock.setText(Integer.toString(medication.getStock()));
        medicationReorder.setText(Integer.toString(medication.getReorderLevel()));
        medicationPrice.setText(medication.getPrice().toPlainString());
        medicationStatus.setForeground(medication.getStock() == 0 ? DANGER
                : medication.isLowStock() ? WARNING : SUCCESS);
        medicationStatus.setText(medication.getStock() == 0 ? "Out of stock"
                : medication.isLowStock() ? "At or below reorder level" : "Stock above reorder level");
    }

    private Prescription selection() {
        String id = selectedId(queue);
        return prescriptions.stream().filter(rx -> rx.getId().equals(id)).findFirst().orElse(null);
    }

    private void showPrescription() {
        Prescription rx = selection();
        dispense.setEnabled(rx != null && rx.getVisitId() != null);
        reject.setEnabled(rx != null && rx.getStatus() == Prescription.Status.PENDING);
        link.setVisible(rx != null && rx.getVisitId() == null);
        if (rx == null) {
            selected.setText("Select a prescription");
            visit.setText("—");
            doctor.setText("—");
            issued.setText("—");
            progressValue.setText("—");
            dispensingProgress.setValue(0);
            rows(lines, new Object[0][]);
            return;
        }
        selected.setText(rx.getId() + "   ·   Patient " + rx.getPatientId());
        visit.setText(rx.getVisitId() == null ? "Needs linking" : rx.getVisitId());
        doctor.setText(rx.getDoctorId());
        issued.setText(rx.getDate().toString());
        long ordered = rx.getItems().stream().mapToLong(PrescriptionItem::getQuantity).sum();
        long dispensed = rx.getItems().stream().mapToLong(PrescriptionItem::getDispensed).sum();
        progressValue.setText(dispensed + " of " + ordered + " units dispensed");
        dispensingProgress.setValue((int) Math.round(100.0 * dispensed / ordered));
        rows(lines, rx.getItems().stream().map(line -> new Object[]{
                name(line), line.getDosage(), line.getFrequency(), line.getDuration(), line.remaining(),
                byId.get(line.getMedicationId()) == null ? 0 : byId.get(line.getMedicationId()).getStock()
        }).toArray(Object[][]::new));
    }

    private String name(PrescriptionItem line) {
        Medication medication = byId.get(line.getMedicationId());
        return medication == null ? line.getMedicationId() : medication.getName();
    }

    private void dispense() {
        Prescription rx = selection();
        if (rx == null) return;
        JPanel grid = flat(new GridLayout(0, 1, 0, 9));
        grid.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        Map<Integer, JSpinner> spinners = new LinkedHashMap<>();
        for (int index = 0; index < rx.getItems().size(); index++) {
            PrescriptionItem line = rx.getItems().get(index);
            if (line.remaining() == 0) continue;
            Medication medication = byId.get(line.getMedicationId());
            int available = medication == null ? 0 : medication.getStock();
            JSpinner quantity = new JSpinner(new SpinnerNumberModel(0, 0, Math.min(available, line.remaining()), 1));
            quantity.setEditor(new JSpinner.NumberEditor(quantity, "0"));
            UIKit.styleTextField(((JSpinner.DefaultEditor) quantity.getEditor()).getTextField());
            JPanel row = flat(new BorderLayout(14, 4));
            JLabel description = label(name(line) + "  •  " + line.remaining() + " remaining  •  " + available + " in stock", 13, true, INK);
            description.setLabelFor(quantity);
            row.add(description, BorderLayout.CENTER);
            row.add(quantity, BorderLayout.EAST);
            String directions = line.getDosage() + " · " + line.getFrequency() + " · " + line.getDuration();
            if (!line.getInstructions().isBlank()) directions += " · " + line.getInstructions();
            JTextArea instructions = new JTextArea(directions, 2, 36);
            instructions.setFont(font(12, false));
            instructions.setForeground(MUTED);
            instructions.setOpaque(false);
            instructions.setEditable(false);
            instructions.setLineWrap(true);
            instructions.setWrapStyleWord(true);
            row.add(instructions, BorderLayout.SOUTH);
            grid.add(row);
            spinners.put(index, quantity);
        }
        JScrollPane content = new JScrollPane(grid);
        content.getViewport().setBackground(CANVAS);
        content.setBorder(BorderFactory.createLineBorder(LINE));
        content.setPreferredSize(new Dimension(490, Math.min(360, 45 + spinners.size() * 69)));
        if (!confirm(this, "Dispense prescription " + rx.getId(), content)) return;
        Map<Integer, Integer> quantities = new LinkedHashMap<>();
        for (var entry : spinners.entrySet()) {
            JSpinner spinner = entry.getValue();
            String text = ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField().getText();
            if (showValidation(this, Validator.wholeNumber(text, "Dispensing quantity"))) return;
            int value = Integer.parseInt(text.trim());
            int maximum = (Integer) ((SpinnerNumberModel) spinner.getModel()).getMaximum();
            if (value > maximum) {
                showValidation(this, "Quantity exceeds the available stock or the prescription remainder.");
                return;
            }
            if (value > 0) quantities.put(entry.getKey(), value);
        }
        String outcome = service.dispense(rx.getId(), quantities);
        if (showValidation(this, outcome)) return;
        Prescription result = service.findPrescription(rx.getId());
        refresh();
        feedback.setText(result.getStatus() == Prescription.Status.DISPENSED
                ? "Prescription dispensed. The visit invoice was updated."
                : "Partial dispensing recorded. The remaining items are still in the queue.");
    }

    private void reject() {
        Prescription rx = selection();
        if (rx == null) return;
        JTextField reason = field(24);
        if (!confirm(this, "Reject prescription " + rx.getId(), form("Reason", reason))) return;
        if (showValidation(this, Validator.required(reason.getText(), "Rejection reason"))) return;
        String outcome = service.reject(rx.getId(), reason.getText());
        if (showValidation(this, outcome)) return;
        refresh();
        feedback.setText("Prescription " + rx.getId() + " was rejected.");
    }

    private void link() {
        Prescription rx = selection();
        if (rx == null) return;
        JTextField visit = field(20);
        if (!confirm(this, "Link prescription to a visit", form("Visit ID", visit))) return;
        if (showValidation(this, Validator.required(visit.getText(), "Visit ID"))) return;
        String outcome = service.linkToVisit(rx.getId(), visit.getText());
        if (showValidation(this, outcome)) return;
        refresh();
        feedback.setText("Prescription linked to the visit.");
    }

    private void addStock() {
        String id = selectedId(inventoryTable);
        if (id == null) return;
        JTextField quantity = field(12);
        if (!confirm(this, "Add stock · " + byId.get(id).getName(), form("Quantity to add", quantity))) return;
        if (showValidation(this, Validator.wholeNumber(quantity.getText(), "Quantity"))) return;
        int count = Integer.parseInt(quantity.getText().trim());
        if (showValidation(this, Validator.positive(count, "Quantity"))) return;
        String outcome = service.addStock(id, count);
        if (showValidation(this, outcome)) return;
        refresh();
        Medication result = byId.get(id);
        feedback.setText(result.getName() + " now has " + result.getStock() + " units in stock.");
    }

    private void addMedication() {
        JTextField id = field(16), name = field(16), category = field(16);
        JTextField stock = field(16), reorder = field(16), price = field(16);
        stock.setText("0");
        reorder.setText("0");
        if (!confirm(this, "Add medication", form("Medication ID", id, "Name", name, "Category", category,
                "Opening stock", stock, "Reorder level", reorder, "Unit price", price))) return;
        String error = Validator.firstError(Validator.required(id.getText(), "Medication ID"),
                Validator.required(name.getText(), "Medication name"), Validator.required(category.getText(), "Category"),
                Validator.wholeNumber(stock.getText(), "Opening stock"),
                Validator.wholeNumber(reorder.getText(), "Reorder level"), Validator.number(price.getText(), "Unit price"));
        if (showValidation(this, error)) return;
        String outcome = service.addMedication(id.getText(), name.getText(), category.getText(),
                Integer.parseInt(stock.getText().trim()), Integer.parseInt(reorder.getText().trim()),
                new BigDecimal(price.getText().trim()));
        if (showValidation(this, outcome)) return;
        refresh();
        feedback.setText("Medication added to inventory.");
    }
}
