package gui;

import exceptions.HospitalException;
import service.Report;
import service.ReportService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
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
    private final JLabel countBadge = UIKit.createBadge("0 rows", UIKit.ACCENT_COLOR,
            UIKit.withAlpha(UIKit.ACCENT_COLOR, 34));
    private final JButton copyBtn = new JButton("Copy CSV");
    private Report lastReport;

    public ReportsPanel(ReportService reportService) {
        this.reportService = reportService;

        setLayout(new BorderLayout(0, 14));
        UIKit.stylePanel(this);
        setBorder(new EmptyBorder(20, 22, 20, 22));

        // Page title
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Hospital Reports");
        UIKit.styleTitle(title);
        JLabel sub = new JLabel("Generate appointment and revenue summaries for any date range.");
        UIKit.styleSecondaryLabel(sub);
        titles.add(title);
        titles.add(Box.createVerticalStrut(3));
        titles.add(sub);

        copyBtn.setEnabled(false);
        UIKit.styleSecondaryButton(copyBtn);
        copyBtn.addActionListener(e -> copyCsv());

        JPanel titleRow = new JPanel(new BorderLayout(12, 0));
        titleRow.setOpaque(false);
        titleRow.add(titles, BorderLayout.WEST);
        JPanel copyWrap = new JPanel(new GridBagLayout());
        copyWrap.setOpaque(false);
        copyWrap.add(copyBtn);
        titleRow.add(copyWrap, BorderLayout.EAST);

        // Filters card
        reportType = new JComboBox<>(new String[]{"Appointments", "Revenue"});
        UIKit.styleComboBox(reportType);
        reportType.setPreferredSize(new Dimension(155, 38));

        fromField = new JTextField(LocalDate.now().minusDays(6).toString(), 10);
        toField = new JTextField(LocalDate.now().toString(), 10);
        UIKit.styleTextField(fromField);
        UIKit.styleTextField(toField);

        JButton generateButton = new JButton("Generate Report");
        UIKit.stylePrimaryButton(generateButton);
        generateButton.setIcon(UIKit.createGlyphIcon(UIKit.Glyph.REPORTS, Color.WHITE, 15));
        generateButton.setIconTextGap(7);

        JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        filterRow.setOpaque(false);
        filterRow.add(fieldLabel("Report"));
        filterRow.add(reportType);
        filterRow.add(Box.createHorizontalStrut(4));
        filterRow.add(fieldLabel("From"));
        filterRow.add(fromField);
        filterRow.add(fieldLabel("To"));
        filterRow.add(toField);
        filterRow.add(Box.createHorizontalStrut(6));
        filterRow.add(generateButton);

        JPanel presets = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        presets.setOpaque(false);
        JLabel quick = new JLabel("Quick range:");
        quick.setFont(UIKit.font(11, true));
        quick.setForeground(UIKit.SECONDARY_TEXT);
        presets.add(quick);
        presets.add(presetChip("Today", LocalDate.now(), LocalDate.now()));
        presets.add(presetChip("Last 7 days", LocalDate.now().minusDays(6), LocalDate.now()));
        presets.add(presetChip("Last 30 days", LocalDate.now().minusDays(29), LocalDate.now()));
        presets.add(presetChip("This month", LocalDate.now().withDayOfMonth(1), LocalDate.now()));

        JPanel filtersCard = UIKit.createCard(new BorderLayout(0, 8));
        filtersCard.setBorder(new EmptyBorder(12, 14, 10, 14));
        filtersCard.add(filterRow, BorderLayout.NORTH);
        filtersCard.add(presets, BorderLayout.SOUTH);

        JPanel topPanel = new JPanel(new BorderLayout(0, 12));
        topPanel.setOpaque(false);
        topPanel.add(titleRow, BorderLayout.NORTH);
        topPanel.add(filtersCard, BorderLayout.CENTER);
        add(topPanel, BorderLayout.NORTH);

        // Report table card
        reportTable = new JTable(createTableModel(new String[]{}, 0)) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getRowCount() == 0) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
                    g2.setFont(UIKit.font(14, false));
                    g2.setColor(UIKit.SECONDARY_TEXT);
                    String msg = lastReport == null
                            ? "Select a report type and date range, then click Generate Report."
                            : "No records found for this date range.";
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(msg, Math.max(12, (getWidth() - fm.stringWidth(msg)) / 2),
                            Math.max(40, getHeight() / 2));
                    g2.dispose();
                }
            }
        };
        UIKit.styleTable(reportTable);
        reportTable.setAutoCreateRowSorter(true);

        JScrollPane scrollPane = new JScrollPane(reportTable);
        UIKit.styleScrollPane(scrollPane);
        JPanel tableCard = UIKit.createCard(new BorderLayout());
        tableCard.setBorder(new EmptyBorder(4, 4, 4, 4));
        tableCard.add(scrollPane, BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);

        // Summary footer card
        summaryLabel = new JLabel("Ready to generate report.");
        summaryLabel.setFont(UIKit.font(14, true));
        summaryLabel.setForeground(UIKit.TEXT_COLOR);

        JPanel summaryPanel = UIKit.createCard(new BorderLayout(12, 0));
        summaryPanel.setBorder(new EmptyBorder(12, 18, 12, 18));
        JPanel summaryLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        summaryLeft.setOpaque(false);
        summaryLeft.add(UIKit.createGlyphIcon(UIKit.Glyph.INFO, UIKit.ACCENT_COLOR, 16) != null
                ? new JLabel(UIKit.createGlyphIcon(UIKit.Glyph.INFO, UIKit.ACCENT_COLOR, 16)) : new JLabel());
        summaryLeft.add(summaryLabel);
        summaryPanel.add(summaryLeft, BorderLayout.WEST);
        summaryPanel.add(countBadge, BorderLayout.EAST);
        add(summaryPanel, BorderLayout.SOUTH);

        generateButton.addActionListener(e -> generateReport());
    }

    private JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(UIKit.font(12, true));
        l.setForeground(UIKit.SECONDARY_TEXT);
        return l;
    }

    private JButton presetChip(String label, LocalDate from, LocalDate to) {
        JButton chip = new JButton(label);
        UIKit.styleSecondaryButton(chip);
        chip.setFont(UIKit.font(11, true));
        chip.setBorder(new EmptyBorder(5, 11, 5, 11));
        chip.addActionListener(e -> {
            fromField.setText(from.toString());
            toField.setText(to.toString());
            generateReport();
        });
        return chip;
    }

    private DefaultTableModel createTableModel(Object[] columns, int rowCount) {
        return new DefaultTableModel(columns, rowCount) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    private void generateReport() {
        try {
            LocalDate from = LocalDate.parse(fromField.getText().trim());
            LocalDate to = LocalDate.parse(toField.getText().trim());

            Report report = "Appointments".equals(reportType.getSelectedItem())
                    ? reportService.appointments(from, to)
                    : reportService.revenue(from, to);

            lastReport = report;
            DefaultTableModel model = createTableModel(report.getColumns().toArray(), 0);
            for (List<String> row : report.getRows()) {
                model.addRow(row.toArray());
            }

            reportTable.setModel(model);
            UIKit.styleTable(reportTable);
            for (int c = 0; c < reportTable.getColumnCount(); c++) {
                String colName = reportTable.getColumnName(c).toLowerCase();
                if (colName.contains("status")) {
                    reportTable.getColumnModel().getColumn(c).setCellRenderer(UIKit.createStatusBadgeRenderer());
                }
            }

            int rowCount = report.getRows().size();
            countBadge.setText(rowCount + (rowCount == 1 ? " row" : " rows"));
            copyBtn.setEnabled(rowCount > 0);
            summaryLabel.setText(rowCount == 0
                    ? report.getSummary() + "  •  No records found."
                    : report.getSummary());
        } catch (DateTimeParseException e) {
            UIKit.showError(this, "Enter dates in YYYY-MM-DD format.");
        } catch (HospitalException e) {
            UIKit.showError(this, e.getMessage());
        }
    }

    private void copyCsv() {
        if (lastReport == null) return;
        StringBuilder sb = new StringBuilder();
        sb.append(String.join(",", lastReport.getColumns().stream().map(ReportsPanel::csvCell).toList())).append('\n');
        for (List<String> row : lastReport.getRows()) {
            sb.append(String.join(",", row.stream().map(ReportsPanel::csvCell).toList())).append('\n');
        }
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(sb.toString()), null);
        UIKit.showSuccess(this, "Report copied to clipboard as CSV.");
    }

    private static String csvCell(String s) {
        if (s == null) return "";
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}