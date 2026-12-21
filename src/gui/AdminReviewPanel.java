package gui;

import model.Appointment;
import model.Consultation;
import model.Doctor;
import model.Invoice;
import model.InvoiceItem;
import model.Medication;
import model.Patient;
import model.Payment;
import model.Prescription;
import model.PrescriptionItem;
import model.QueueEntry;
import service.AppointmentService;
import service.BillingService;
import service.ConsultationService;
import service.PatientService;
import service.PharmacyService;
import service.QueueService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Point;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Read-only views of operational records for the administrator. */
final class AdminReviewPanel extends JPanel {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH);
    private static final Set<String> DETAIL_FIELDS = Set.of(
            "Address", "Date of birth", "Emergency contact", "Allergies", "Symptoms", "Vitals",
            "Notes", "Tests", "Rejection reason", "Cancellation reason", "Instructions");

    private AdminReviewPanel(String title, String description, UIKit.Glyph glyph, JComponent records) {
        super(new BorderLayout(0, 16));
        UIKit.stylePanel(this);
        setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel header = UIKit.createCard(new BorderLayout(12, 0));
        header.setBorder(new EmptyBorder(15, 16, 15, 16));
        header.add(UIKit.createIconBadge(glyph, UIKit.ACCENT_COLOR,
                UIKit.withAlpha(UIKit.ACCENT_COLOR, 28), 42), BorderLayout.WEST);

        JPanel labels = new JPanel();
        labels.setOpaque(false);
        labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
        JLabel heading = new JLabel(title);
        heading.setFont(UIKit.font(24, true));
        heading.setForeground(UIKit.TEXT_COLOR);
        JLabel subtitle = new JLabel(description);
        UIKit.styleSecondaryLabel(subtitle);
        labels.add(heading);
        labels.add(Box.createVerticalStrut(4));
        labels.add(subtitle);
        header.add(labels, BorderLayout.CENTER);

        JPanel mode = new JPanel(new FlowLayout(FlowLayout.TRAILING, 0, 0));
        mode.setOpaque(false);
        mode.add(UIKit.createBadge("Read only", UIKit.ACCENT_COLOR, UIKit.withAlpha(UIKit.ACCENT_COLOR, 32)));
        header.add(mode, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);
        add(records, BorderLayout.CENTER);
    }

    static AdminReviewPanel patients(PatientService patients) {
        DefaultTableModel rows = columns("Patient ID", "Name", "Phone", "Address", "Date of birth",
                "Emergency contact", "Allergies", "Status");
        for (Patient p : patients.search("")) {
            rows.addRow(new Object[]{p.getId(), p.getName(), p.getPhone(), p.getAddress(), p.getBirthDate(),
                    p.getEmergencyContact(), p.getAllergies(), p.isActive() ? "Active" : "Inactive"});
        }
        return new AdminReviewPanel("Patients", "Registered patients and contact details", UIKit.Glyph.PATIENTS, table(rows));
    }

    static AdminReviewPanel appointments(String title, List<Doctor> doctors, AppointmentService appointments) {
        DefaultTableModel rows = columns("Appointment ID", "Patient ID", "Doctor ID", "Doctor", "Start",
                "Minutes", "Status");
        for (Doctor doctor : doctors) {
            for (Appointment a : appointments.forDoctor(doctor.getId())) {
                rows.addRow(new Object[]{a.getId(), a.getPatientId(), doctor.getId(), doctor.getName(),
                        a.getStartTime(), a.getDuration(), a.getStatus()});
            }
        }
        return new AdminReviewPanel(title, "Appointments by doctor, patient and date", UIKit.Glyph.APPOINTMENTS, table(rows));
    }

    static AdminReviewPanel queue(QueueService queue) {
        DefaultTableModel rows = columns("Token", "Appointment ID", "Priority", "Status", "Check-in time",
                "Missed calls");
        for (QueueEntry q : queue.getAllEntries()) {
            rows.addRow(new Object[]{q.getToken(), q.getAppointmentId(), q.getPriority(), q.getStatus(),
                    q.getCheckInTime(), q.getMissedCalls()});
        }
        return new AdminReviewPanel("Queue", "Patient tokens and visit progress", UIKit.Glyph.QUEUE, table(rows));
    }

    static AdminReviewPanel consultations(List<Doctor> doctors, PatientService patients,
                                           ConsultationService consultations) {
        Map<String, String> names = doctors.stream()
                .collect(Collectors.toMap(Doctor::getId, Doctor::getName));
        DefaultTableModel rows = columns("Visit ID", "Appointment ID", "Patient", "Doctor", "Date",
                "Symptoms", "Vitals", "Diagnosis", "Notes", "Tests");
        for (Patient p : patients.search("")) {
            for (Consultation c : consultations.history(p.getId())) {
                String doctor = names.getOrDefault(c.getDoctorId(), c.getDoctorId());
                rows.addRow(new Object[]{c.getId(), c.getAppointmentId(), p.getName() + " (" + p.getId() + ")",
                        doctor + " (" + c.getDoctorId() + ")", c.getDate(), c.getSymptoms(), c.getVitals(),
                        c.getDiagnosis(), c.getNotes(), c.getTests()});
            }
        }
        return new AdminReviewPanel("Consultation history", "Saved visits, diagnoses and clinical notes",
                UIKit.Glyph.CONSULTATION, table(rows));
    }

    static AdminReviewPanel pharmacy(PharmacyService pharmacy) {
        List<Medication> medications = pharmacy.inventory();
        Map<String, String> names = medications.stream()
                .collect(Collectors.toMap(Medication::getId, Medication::getName));
        DefaultTableModel stock = columns("Medication ID", "Medication", "Category", "Stock", "Reorder level",
                "Unit price", "Status");
        for (Medication m : medications) {
            String status = m.getStock() == 0 ? "Out of stock" : m.isLowStock() ? "Low stock" : "In stock";
            stock.addRow(new Object[]{m.getId(), m.getName(), m.getCategory(), m.getStock(), m.getReorderLevel(),
                    m.getPrice(), status});
        }
        DefaultTableModel prescriptions = columns("Prescription ID", "Visit ID", "Patient ID", "Doctor ID",
                "Date", "Status", "Rejection reason");
        DefaultTableModel items = columns("Prescription ID", "Medication", "Requested", "Dispensed",
                "Remaining", "Dosage", "Frequency", "Duration", "Instructions");
        for (Prescription rx : pharmacy.getPrescriptions()) {
            prescriptions.addRow(new Object[]{rx.getId(), rx.getVisitId(), rx.getPatientId(), rx.getDoctorId(),
                    rx.getDate(), rx.getStatus(), rx.getRejectionReason()});
            for (PrescriptionItem item : rx.getItems()) {
                items.addRow(new Object[]{rx.getId(), names.getOrDefault(item.getMedicationId(), item.getMedicationId()),
                        item.getQuantity(), item.getDispensed(), item.remaining(), item.getDosage(), item.getFrequency(),
                        item.getDuration(), item.getInstructions()});
            }
        }
        JTabbedPane tabs = new JTabbedPane();
        UIKit.styleTabbedPane(tabs);
        tabs.addTab("Inventory", table(stock));
        tabs.addTab("Prescriptions", table(prescriptions));
        tabs.addTab("Prescription items", table(items));
        return new AdminReviewPanel("Pharmacy", "Inventory, prescriptions and dispensing history", UIKit.Glyph.PHARMACY, tabs);
    }

    static AdminReviewPanel billing(BillingService billing) {
        DefaultTableModel invoices = columns("Invoice ID", "Patient ID", "Subtotal", "Discount", "Total",
                "Paid", "Due", "Status", "Cancellation reason");
        DefaultTableModel items = columns("Invoice ID", "Description", "Quantity", "Unit price", "Amount");
        DefaultTableModel payments = columns("Invoice ID", "Reference", "Date", "Method", "Amount");
        for (Invoice i : billing.allInvoices()) {
            invoices.addRow(new Object[]{i.getId(), i.getPatientId(), i.subtotal(), i.discount(), i.total(),
                    i.paid(), i.remaining(), i.getState(), i.getCancellationReason()});
            for (InvoiceItem item : i.getItems()) {
                items.addRow(new Object[]{i.getId(), item.getDescription(), item.getQuantity(),
                        item.getUnitPrice(), item.amount()});
            }
            for (Payment p : i.getPayments()) {
                payments.addRow(new Object[]{i.getId(), p.getReference(), p.getDate(), p.getMethod(), p.getAmount()});
            }
        }
        JTabbedPane tabs = new JTabbedPane();
        UIKit.styleTabbedPane(tabs);
        tabs.addTab("Invoices", table(invoices));
        tabs.addTab("Invoice items", table(items));
        tabs.addTab("Payment history", table(payments));
        return new AdminReviewPanel("Billing", "Invoices, outstanding balances and recorded payments", UIKit.Glyph.BILLING, tabs);
    }

    private static DefaultTableModel columns(String... headers) {
        return new DefaultTableModel(headers, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private static JComponent table(DefaultTableModel model) {
        JTable grid = new JTable(model) {
            @Override
            public boolean getScrollableTracksViewportWidth() {
                return getParent() instanceof JViewport viewport && viewport.getWidth() >= getPreferredSize().width;
            }

            @Override
            public String getToolTipText(MouseEvent event) {
                Point point = event.getPoint();
                int row = rowAtPoint(point);
                int column = columnAtPoint(point);
                if (row < 0 || column < 0) return null;
                return display(getValueAt(row, column));
            }
        };
        UIKit.styleTable(grid);
        grid.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        configureColumns(grid, model);
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
        grid.setRowSorter(sorter);

        JTextField search = new JTextField(24);
        search.getAccessibleContext().setAccessibleName("Search records");
        JButton clear = new JButton("Clear");
        UIKit.styleSecondaryButton(clear);
        clear.addActionListener(event -> {
            search.setText("");
            search.requestFocusInWindow();
        });
        JLabel count = UIKit.createBadge("", UIKit.ACCENT_COLOR, UIKit.withAlpha(UIKit.ACCENT_COLOR, 28));
        JPanel toolbar = new JPanel(new BorderLayout(8, 0));
        toolbar.setOpaque(false);
        toolbar.add(UIKit.createSearchField(search, "Search all record fields"), BorderLayout.CENTER);
        JPanel searchActions = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        searchActions.setOpaque(false);
        searchActions.add(clear);
        searchActions.add(count);
        toolbar.add(searchActions, BorderLayout.EAST);

        JScrollPane tableScroll = scroll(grid);
        tableScroll.setColumnHeaderView(grid.getTableHeader());
        JLabel empty = new JLabel("No records yet", SwingConstants.CENTER);
        empty.setFont(UIKit.font(14, true));
        empty.setForeground(UIKit.SECONDARY_TEXT);
        JPanel tableBody = new JPanel(new java.awt.CardLayout());
        tableBody.setOpaque(false);
        tableBody.add(tableScroll, "table");
        tableBody.add(empty, "empty");
        JPanel records = UIKit.createCard(new BorderLayout(0, 10));
        records.setBorder(new EmptyBorder(12, 12, 12, 12));
        records.setPreferredSize(new Dimension(700, 420));
        records.setMinimumSize(new Dimension(330, 200));
        records.add(toolbar, BorderLayout.NORTH);
        records.add(tableBody, BorderLayout.CENTER);

        JLabel detailTitle = new JLabel("Record details");
        UIKit.styleHeading(detailTitle);
        JLabel recordId = new JLabel();
        recordId.setForeground(UIKit.ACCENT_COLOR);
        recordId.setFont(UIKit.font(13, true));
        recordId.putClientProperty("html.disable", true);
        JPanel detailsHeader = new JPanel(new java.awt.GridLayout(0, 1, 0, 5));
        detailsHeader.setOpaque(false);
        detailsHeader.add(detailTitle);
        detailsHeader.add(recordId);

        JPanel detailFields = new JPanel(new java.awt.GridBagLayout());
        detailFields.setBackground(UIKit.SURFACE_COLOR);
        JScrollPane detailScroll = scroll(detailFields);
        detailScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        detailScroll.setBorder(null);
        JPanel details = UIKit.createCard(new BorderLayout(0, 12));
        details.setBorder(new EmptyBorder(14, 14, 14, 14));
        details.setPreferredSize(new Dimension(275, 420));
        details.setMinimumSize(new Dimension(200, 200));
        details.add(detailsHeader, BorderLayout.NORTH);
        details.add(detailScroll, BorderLayout.CENTER);

        Runnable refresh = () -> {
            int visible = grid.getRowCount();
            int total = model.getRowCount();
            count.setText(visible == total ? total + (total == 1 ? " record" : " records") : visible + " of " + total);
            empty.setText(total == 0 ? "No records yet" : "No matching records");
            ((java.awt.CardLayout) tableBody.getLayout()).show(tableBody, visible == 0 ? "empty" : "table");
            clear.setEnabled(!search.getText().isEmpty());
            if (visible > 0 && grid.getSelectedRow() < 0) grid.setRowSelectionInterval(0, 0);
            showRecord(grid, model, recordId, detailFields);
        };
        grid.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) showRecord(grid, model, recordId, detailFields);
        });
        sorter.addRowSorterListener(event -> SwingUtilities.invokeLater(refresh));
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { filter(); }
            @Override public void removeUpdate(DocumentEvent event) { filter(); }
            @Override public void changedUpdate(DocumentEvent event) { filter(); }

            private void filter() {
                String term = search.getText().strip().toLowerCase(Locale.ROOT);
                sorter.setRowFilter(term.isEmpty() ? null : new RowFilter<DefaultTableModel, Integer>() {
                    @Override public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> entry) {
                        for (int i = 0; i < entry.getValueCount(); i++) {
                            String value = display(entry.getValue(i)).toLowerCase(Locale.ROOT);
                            if (value.contains(term)) return true;
                        }
                        return false;
                    }
                });
                refresh.run();
            }
        });
        search.addActionListener(event -> grid.requestFocusInWindow());

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, records, details);
        split.setBackground(UIKit.BACKGROUND_COLOR);
        split.setBorder(null);
        split.setContinuousLayout(true);
        split.setResizeWeight(1.0);
        split.setDividerSize(12);
        refresh.run();
        return split;
    }

    private static void configureColumns(JTable grid, DefaultTableModel model) {
        DefaultTableCellRenderer cells = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean selected, boolean focused, int row, int column) {
                super.getTableCellRendererComponent(table, display(value), selected, focused, row, column);
                setBorder(new EmptyBorder(0, 12, 0, 10));
                setHorizontalAlignment(value instanceof Number ? SwingConstants.RIGHT : SwingConstants.LEFT);
                putClientProperty("html.disable", true);
                return this;
            }
        };
        grid.setDefaultRenderer(Object.class, cells);
        for (int i = model.getColumnCount() - 1; i >= 0; i--) {
            TableColumn column = grid.getColumnModel().getColumn(i);
            String name = model.getColumnName(i);
            if (DETAIL_FIELDS.contains(name)) {
                grid.removeColumn(column);
                continue;
            }
            column.setMinWidth(name.endsWith(" ID") ? 98 : 88);
            column.setPreferredWidth(switch (name) {
                case "Date", "Start", "Check-in time" -> 150;
                case "Name", "Patient", "Doctor", "Medication", "Description", "Diagnosis", "Reference" -> 155;
                case "Status" -> 135;
                default -> 108;
            });
            if (name.equals("Status") || name.equals("Priority")) {
                column.setCellRenderer(UIKit.createStatusBadgeRenderer());
            }
        }
        grid.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
    }

    private static void showRecord(JTable grid, DefaultTableModel model, JLabel recordId, JPanel fields) {
        fields.removeAll();
        java.awt.GridBagConstraints position = new java.awt.GridBagConstraints();
        position.gridx = 0;
        position.gridy = 0;
        position.weightx = 1;
        position.fill = java.awt.GridBagConstraints.HORIZONTAL;
        position.anchor = java.awt.GridBagConstraints.NORTHWEST;
        int selected = grid.getSelectedRow();
        if (selected < 0) {
            recordId.setText("No record selected");
        } else {
            int row = grid.convertRowIndexToModel(selected);
            recordId.setText(display(model.getValueAt(row, 0)));
            for (int i = 1; i < model.getColumnCount(); i++) {
                JLabel name = new JLabel(model.getColumnName(i));
                name.setFont(UIKit.font(11, true));
                name.setForeground(UIKit.SECONDARY_TEXT);
                position.insets = new java.awt.Insets(5, 0, 2, 0);
                fields.add(name, position);
                position.gridy++;

                JTextArea value = new JTextArea(display(model.getValueAt(row, i)), 0, 20);
                value.setOpaque(false);
                value.setEditable(false);
                value.setLineWrap(true);
                value.setWrapStyleWord(true);
                value.setFont(UIKit.font(13, false));
                value.setForeground(UIKit.TEXT_COLOR);
                position.insets = new java.awt.Insets(0, 0, 8, 0);
                fields.add(value, position);
                position.gridy++;
            }
        }
        position.weighty = 1;
        position.insets = new java.awt.Insets(0, 0, 0, 0);
        fields.add(Box.createVerticalGlue(), position);
        if (fields.getParent() instanceof JViewport viewport) viewport.setViewPosition(new Point());
        fields.revalidate();
        fields.repaint();
    }

    private static JScrollPane scroll(Component view) {
        JScrollPane pane = new JScrollPane(view);
        UIKit.styleScrollPane(pane);
        return pane;
    }

    private static String display(Object value) {
        if (value == null || value.toString().isBlank()) return "—";
        if (value instanceof LocalDateTime date) return date.format(DATE_TIME);
        if (value instanceof BigDecimal amount) return amount.toPlainString();
        if (value instanceof Enum<?> item) {
            String label = item.name().replace('_', ' ').toLowerCase(Locale.ROOT);
            return Character.toUpperCase(label.charAt(0)) + label.substring(1);
        }
        return value.toString();
    }
}
