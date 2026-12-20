package gui;

import model.Appointment;
import model.Medication;
import service.DashboardService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;

public class DashboardPanel extends JPanel {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private final DashboardService dashboardService;
    private final JLabel appointmentsCount = new JLabel();
    private final JLabel completedCount = new JLabel();
    private final JLabel revenue = new JLabel();
    private final JLabel lowStockCount = new JLabel();
    private final DefaultListModel<String> stockModel = new DefaultListModel<>();
    private final WeeklyChart weeklyChart = new WeeklyChart();
    private final DefaultTableModel scheduleModel = new DefaultTableModel(
            new String[]{"Patient ID", "Doctor ID", "Time", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    public DashboardPanel(DashboardService dashboardService) {
        this.dashboardService = Objects.requireNonNull(dashboardService);
        setLayout(new BorderLayout(0, 14));
        setBorder(new EmptyBorder(20, 20, 20, 20));
        UIKit.stylePanel(this);

        JPanel top = new JPanel(new BorderLayout(0, 14));
        top.setOpaque(false);
        top.add(createHeader(), BorderLayout.NORTH);
        top.add(createStats(), BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);
        add(createContent(), BorderLayout.CENTER);

        refreshDashboard();
    }

    private JPanel createHeader() {
        JLabel title = new JLabel("Hospital Dashboard");
        UIKit.styleTitle(title);
        JButton refresh = new JButton("Refresh");
        UIKit.stylePrimaryButton(refresh);
        refresh.addActionListener(event -> refreshDashboard());

        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        header.add(title, BorderLayout.LINE_START);
        header.add(refresh, BorderLayout.LINE_END);
        return header;
    }

    private JPanel createStats() {
        JPanel cards = new JPanel(new GridLayout(1, 4, 12, 0));
        cards.setOpaque(false);
        cards.add(createStat("Today's appointments", appointmentsCount));
        cards.add(createStat("Completed visits", completedCount));
        cards.add(createStat("Today's revenue", revenue));
        cards.add(createStat("Low stock", lowStockCount));
        return cards;
    }

    private JPanel createContent() {
        JTable schedule = new JTable(scheduleModel);
        UIKit.styleTable(schedule);
        schedule.setAutoCreateRowSorter(true);
        schedule.getAccessibleContext().setAccessibleName("Today's schedule");

        JList<String> stock = new JList<>(stockModel);
        stock.setFont(UIKit.BODY_FONT);
        stock.setBackground(UIKit.SURFACE_COLOR);
        stock.setForeground(UIKit.TEXT_COLOR);
        stock.setSelectionBackground(UIKit.PRIMARY_COLOR);
        stock.setSelectionForeground(UIKit.TEXT_COLOR);
        stock.getAccessibleContext().setAccessibleName("Low stock medications");

        JPanel rightColumn = new JPanel(new GridLayout(2, 1, 0, 12));
        rightColumn.setOpaque(false);
        rightColumn.add(createSection("Weekly appointments", weeklyChart));
        rightColumn.add(createSection("Low stock medications", scroll(stock)));

        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridy = 0;
        constraints.weightx = 0.6;
        constraints.weighty = 1;
        constraints.fill = GridBagConstraints.BOTH;
        constraints.insets = new Insets(0, 0, 0, 12);
        content.add(createSection("Today's schedule", scroll(schedule)), constraints);

        constraints.gridx = 1;
        constraints.weightx = 0.4;
        constraints.insets = new Insets(0, 0, 0, 0);
        content.add(rightColumn, constraints);
        return content;
    }

    private JPanel createStat(String title, JLabel value) {
        JLabel label = new JLabel(title);
        UIKit.styleSecondaryLabel(label);
        UIKit.styleTitle(value);
        value.setForeground(UIKit.ACCENT_COLOR);

        JPanel card = new JPanel(new BorderLayout(0, 6));
        UIKit.styleCard(card);
        card.add(label, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    private JPanel createSection(String title, JComponent content) {
        JLabel heading = new JLabel(title);
        UIKit.styleHeading(heading);
        JPanel card = new JPanel(new BorderLayout(0, 10));
        UIKit.styleCard(card);
        card.add(heading, BorderLayout.NORTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JScrollPane scroll(JComponent content) {
        JScrollPane scroll = new JScrollPane(content);
        if (content instanceof JTable table) scroll.setColumnHeaderView(table.getTableHeader());
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UIKit.SURFACE_COLOR);
        scroll.setPreferredSize(new Dimension(0, 0));
        return scroll;
    }

    private void refreshDashboard() {
        try {
            String appointments = String.valueOf(dashboardService.todayAppointmentCount());
            String completed = String.valueOf(dashboardService.todayCompletedCount());
            String totalRevenue = dashboardService.todayRevenue().toPlainString();
            String lowStock = String.valueOf(dashboardService.lowStockCount());
            var weeklyCounts = new TreeMap<>(dashboardService.weeklyAppointments());

            var scheduleRows = new ArrayList<Object[]>();
            for (Appointment appointment : dashboardService.todaySchedule()) {
                scheduleRows.add(new Object[]{
                        appointment.getPatientId(),
                        appointment.getDoctorId(),
                        appointment.getStartTime().format(TIME_FORMAT),
                        appointment.getStatus().name()
                });
            }

            var stockRows = new ArrayList<String>();
            for (Medication medication : dashboardService.lowStockMedications()) {
                stockRows.add(medication.getName() + "  •  Stock: " + medication.getStock());
            }

            appointmentsCount.setText(appointments);
            completedCount.setText(completed);
            revenue.setText(totalRevenue);
            lowStockCount.setText(lowStock);
            scheduleModel.setRowCount(0);
            scheduleRows.forEach(scheduleModel::addRow);
            stockModel.clear();
            if (stockRows.isEmpty()) stockModel.addElement("No low stock medications.");
            else stockModel.addAll(stockRows);
            weeklyChart.setCounts(weeklyCounts);
        } catch (RuntimeException failure) {
            UIKit.showError(this, "Could not refresh the dashboard. " + failure.getMessage());
        }
    }

    private static final class WeeklyChart extends JPanel {
        private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("dd/MM");
        private SortedMap<LocalDate, Integer> counts = new TreeMap<>();

        WeeklyChart() {
            setBackground(UIKit.SURFACE_COLOR);
            setPreferredSize(new Dimension(230, 125));
            getAccessibleContext().setAccessibleName("Daily appointment counts");
        }

        void setCounts(SortedMap<LocalDate, Integer> counts) {
            this.counts = counts;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D chart = (Graphics2D) graphics.create();
            try {
                chart.setFont(UIKit.SMALL_FONT);
                if (counts.isEmpty()) {
                    chart.setColor(UIKit.SECONDARY_TEXT);
                    chart.drawString("No appointment data.", 8, 20);
                    return;
                }

                int bottom = getHeight() - 22;
                int slotWidth = (getWidth() - 16) / counts.size();
                if (slotWidth < 1 || bottom < 24) return;
                int peak = counts.values().stream().mapToInt(Integer::intValue).max().orElse(0);
                int barWidth = Math.min(30, Math.max(1, slotWidth / 2));
                chart.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                chart.setColor(UIKit.BORDER_COLOR);
                chart.drawLine(8, bottom, getWidth() - 8, bottom);

                int center = 8 + slotWidth / 2;
                for (Map.Entry<LocalDate, Integer> entry : counts.entrySet()) {
                    int count = entry.getValue();
                    int height = peak == 0 ? 0 : (int) Math.round((double) count / peak * (bottom - 22));
                    if (height > 0) {
                        chart.setColor(UIKit.PRIMARY_COLOR);
                        chart.fillRoundRect(center - barWidth / 2, bottom - height, barWidth, height, 6, 6);
                    }
                    chart.setColor(UIKit.TEXT_COLOR);
                    drawCentered(chart, Integer.toString(count), center, bottom - height - 5, slotWidth);
                    chart.setColor(UIKit.SECONDARY_TEXT);
                    drawCentered(chart, entry.getKey().format(DAY_FORMAT), center, bottom + 16, slotWidth);
                    center += slotWidth;
                }
            } finally {
                chart.dispose();
            }
        }

        private void drawCentered(Graphics2D chart, String text, int center, int y, int slotWidth) {
            int textWidth = chart.getFontMetrics().stringWidth(text);
            if (textWidth <= slotWidth) chart.drawString(text, center - textWidth / 2, y);
        }
    }
}
