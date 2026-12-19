package gui;

import service.Report;
import service.ReportService;
import exceptions.HospitalException;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.border.EmptyBorder;

import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

public class ReportsPanel extends JPanel {

    private final ReportService reportService;

    private final JComboBox<String> reportType;
    private final JTextField fromField;
    private final JTextField toField;

    private final JTable reportTable;
    private final JLabel summaryLabel;

    public ReportsPanel(ReportService reportService) {
        this.reportService = reportService;

        setLayout(new BorderLayout(15, 15));
        UIKit.stylePanel(this);
        setBorder(new EmptyBorder(20, 20, 20, 20));

        // Page title
        JLabel title = new JLabel("Hospital Reports");
        UIKit.styleTitle(title);

        // Report type
        reportType = new JComboBox<>(
                new String[]{"Appointments", "Revenue"});
        UIKit.styleComboBox(reportType);

        // Date fields
        fromField = new JTextField(
                LocalDate.now().minusDays(6).toString(), 10);

        toField = new JTextField(
                LocalDate.now().toString(), 10);

        UIKit.styleTextField(fromField);
        UIKit.styleTextField(toField);

        // Generate button
        JButton generateButton = new JButton("Generate");
        UIKit.stylePrimaryButton(generateButton);

        // Report filters
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 8));
        UIKit.styleCard(filters);

        JLabel typeLabel = new JLabel("Report");
        JLabel fromLabel = new JLabel("From");
        JLabel toLabel = new JLabel("To");

        UIKit.styleLabel(typeLabel);
        UIKit.styleLabel(fromLabel);
        UIKit.styleLabel(toLabel);

        filters.add(typeLabel);
        filters.add(reportType);
        filters.add(fromLabel);
        filters.add(fromField);
        filters.add(toLabel);
        filters.add(toField);
        filters.add(generateButton);

        // Put the title and filters at the top
        JPanel topPanel = new JPanel(new BorderLayout(0, 15));
        UIKit.stylePanel(topPanel);

        topPanel.add(title, BorderLayout.NORTH);
        topPanel.add(filters, BorderLayout.CENTER);

        add(topPanel, BorderLayout.NORTH);

        // Report table
        reportTable = new JTable(createTableModel(
                new String[]{}, 0));

        UIKit.styleTable(reportTable);
        reportTable.setAutoCreateRowSorter(true);

        JScrollPane scrollPane = new JScrollPane(reportTable);
        scrollPane.getViewport().setBackground(
                UIKit.SURFACE_COLOR);

        add(scrollPane, BorderLayout.CENTER);

        // Report summary
        summaryLabel = new JLabel(
                "Select a report and click Generate.");

        UIKit.styleLabel(summaryLabel);

        JPanel summaryPanel = new JPanel(
                new BorderLayout());

        UIKit.styleCard(summaryPanel);
        summaryPanel.add(summaryLabel, BorderLayout.CENTER);

        add(summaryPanel, BorderLayout.SOUTH);

        generateButton.addActionListener(
                e -> generateReport());
    }

    // Keep report results read-only
    private DefaultTableModel createTableModel(
            Object[] columns, int rowCount) {

        return new DefaultTableModel(columns, rowCount) {
            @Override
            public boolean isCellEditable(
                    int row, int column) {
                return false;
            }
        };
    }

    private void generateReport() {

        try {
            LocalDate from = LocalDate.parse(
                    fromField.getText().trim());

            LocalDate to = LocalDate.parse(
                    toField.getText().trim());

            Report report;

            if ("Appointments".equals(
                    reportType.getSelectedItem())) {

                report = reportService.appointments(
                        from, to);

            } else {

                report = reportService.revenue(
                        from, to);
            }

            // Create the table with the report's columns
            DefaultTableModel model = createTableModel(
                    report.getColumns().toArray(), 0);

            // Add the report rows
            for (List<String> row : report.getRows()) {
                model.addRow(row.toArray());
            }

            reportTable.setModel(model);

            // Show the summary
            if (report.getRows().isEmpty()) {
                summaryLabel.setText(
                        report.getSummary()
                                + " | No records found.");
            } else {
                summaryLabel.setText(
                        report.getSummary());
            }

        } catch (DateTimeParseException e) {

            UIKit.showError(
                    this,
                    "Enter dates in YYYY-MM-DD format.");

        } catch (HospitalException e) {

            UIKit.showError(
                    this,
                    e.getMessage());
        }
    }
}