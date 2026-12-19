package gui;

import service.DashboardService;
import model.Appointment;
import model.Medication;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.border.EmptyBorder;

import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;

public class DashboardPanel extends JPanel {

    private final DashboardService dashboardService;

    private final JLabel appointmentsCount = new JLabel();
    private final JLabel completedCount = new JLabel();
    private final JLabel revenueCount = new JLabel();
    private final JLabel lowStockCount = new JLabel();

    private final JTable scheduleTable = new JTable();
    private final DefaultTableModel scheduleModel;

    private final DefaultListModel<String> stockModel =
            new DefaultListModel<>();

    private final WeeklyChart weeklyChart = new WeeklyChart();

    public DashboardPanel(DashboardService dashboardService) {

        this.dashboardService = dashboardService;

        setLayout(new BorderLayout(15, 15));
        UIKit.stylePanel(this);
        setBorder(new EmptyBorder(20, 20, 20, 20));

        // Header
        JPanel header = new JPanel(new BorderLayout());
        UIKit.stylePanel(header);

        JLabel title = new JLabel("Hospital Dashboard");
        UIKit.styleTitle(title);

        JButton refreshButton = new JButton("Refresh");
        UIKit.stylePrimaryButton(refreshButton);

        header.add(title, BorderLayout.WEST);
        header.add(refreshButton, BorderLayout.EAST);

        // Statistics cards
        JPanel cards = new JPanel(
                new GridLayout(1, 4, 12, 12));

        UIKit.stylePanel(cards);

        cards.add(createCard(
                "Today's Appointments", appointmentsCount));

        cards.add(createCard(
                "Completed Visits", completedCount));

        cards.add(createCard(
                "Today's Revenue", revenueCount));

        cards.add(createCard(
                "Low Stock", lowStockCount));

        JPanel topPanel = new JPanel(
                new BorderLayout(0, 15));

        UIKit.stylePanel(topPanel);

        topPanel.add(header, BorderLayout.NORTH);
        topPanel.add(cards, BorderLayout.CENTER);

        add(topPanel, BorderLayout.NORTH);

        // Today's schedule
        scheduleModel = new DefaultTableModel(
                new String[]{
                        "Patient ID",
                        "Doctor ID",
                        "Time",
                        "Status"
                }, 0) {

            @Override
            public boolean isCellEditable(
                    int row, int column) {
                return false;
            }
        };

        scheduleTable.setModel(scheduleModel);
        UIKit.styleTable(scheduleTable);
        scheduleTable.setAutoCreateRowSorter(true);

        JLabel scheduleTitle =
                new JLabel("Today's Schedule");

        UIKit.styleHeading(scheduleTitle);

        JPanel schedulePanel = new JPanel(
                new BorderLayout(0, 10));

        UIKit.styleCard(schedulePanel);

        JScrollPane scheduleScroll =
                new JScrollPane(scheduleTable);

        scheduleScroll.getViewport().setBackground(
                UIKit.SURFACE_COLOR);

        schedulePanel.add(
                scheduleTitle, BorderLayout.NORTH);

        schedulePanel.add(
                scheduleScroll, BorderLayout.CENTER);

        // Weekly chart
        JPanel chartPanel = new JPanel(
                new BorderLayout(0, 10));

        UIKit.styleCard(chartPanel);

        JLabel chartTitle =
                new JLabel("Weekly Appointments");

        UIKit.styleHeading(chartTitle);

        chartPanel.add(chartTitle, BorderLayout.NORTH);
        chartPanel.add(weeklyChart, BorderLayout.CENTER);

        // Main dashboard content
        JPanel content = new JPanel(
                new GridLayout(2, 1, 0, 15));

        UIKit.stylePanel(content);

        content.add(chartPanel);
        content.add(schedulePanel);

        add(content, BorderLayout.CENTER);

        // Low stock list
        JPanel stockPanel = new JPanel(
                new BorderLayout(0, 8));

        UIKit.styleCard(stockPanel);

        JLabel stockTitle = new JLabel("Low Stock Medications");
        UIKit.styleHeading(stockTitle);

        JList<String> stockList = new JList<>(stockModel);

        stockList.setFont(UIKit.BODY_FONT);
        stockList.setBackground(UIKit.SURFACE_COLOR);
        stockList.setForeground(UIKit.TEXT_COLOR);

        stockPanel.add(stockTitle, BorderLayout.NORTH);
        stockPanel.add(
                new JScrollPane(stockList),
                BorderLayout.CENTER);

        stockPanel.setPreferredSize(
                new Dimension(0, 130));

        add(stockPanel, BorderLayout.SOUTH);

        refreshButton.addActionListener(
                e -> refreshDashboard());

        refreshDashboard();
    }

    private JPanel createCard(
            String title, JLabel valueLabel) {

        JPanel card = new JPanel(
                new BorderLayout(0, 8));

        UIKit.styleCard(card);

        JLabel titleLabel = new JLabel(title);
        UIKit.styleSecondaryLabel(titleLabel);

        valueLabel.setFont(UIKit.TITLE_FONT);
        valueLabel.setForeground(UIKit.ACCENT_COLOR);

        card.add(titleLabel, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);

        return card;
    }

    private void refreshDashboard() {

        try {
            // Update the cards
            appointmentsCount.setText(
                    String.valueOf(
                            dashboardService.todayAppointmentCount()));

            completedCount.setText(
                    String.valueOf(
                            dashboardService.todayCompletedCount()));

            revenueCount.setText(
                    dashboardService.todayRevenue().toPlainString());

            lowStockCount.setText(
                    String.valueOf(
                            dashboardService.lowStockCount()));

            // Update today's schedule
            scheduleModel.setRowCount(0);

            DateTimeFormatter timeFormat =
                    DateTimeFormatter.ofPattern("HH:mm");

            for (Appointment appointment :
                    dashboardService.todaySchedule()) {

                scheduleModel.addRow(new Object[]{
                        appointment.getPatientId(),
                        appointment.getDoctorId(),
                        appointment.getStartTime().format(timeFormat),
                        appointment.getStatus().name()
                });
            }

            // Update low stock medications
            stockModel.clear();

            for (Medication medication :
                    dashboardService.lowStockMedications()) {

                stockModel.addElement(
                        medication.getName()
                                + " | Stock: "
                                + medication.getStock());
            }

            if (stockModel.isEmpty()) {
                stockModel.addElement(
                        "No low stock medications.");
            }

            // Update the chart
            weeklyChart.setCounts(
                    dashboardService.weeklyAppointments());

        } catch (RuntimeException e) {
            UIKit.showError(
                    this,
                    "Could not refresh the dashboard. "
                            + e.getMessage());
        }
    }

    private static class WeeklyChart extends JPanel {

        private Map<LocalDate, Integer> counts = Map.of();

        public WeeklyChart() {
            setBackground(UIKit.SURFACE_COLOR);
            setPreferredSize(new Dimension(400, 160));
        }

        public void setCounts(Map<LocalDate, Integer> counts) {
            this.counts = counts;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);

            if (counts.isEmpty()) {
                return;
            }

            Graphics2D g = (Graphics2D) graphics.create();

            try {
                g.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);

                int max = 1;

                for (int count : counts.values()) {
                    max = Math.max(max, count);
                }

                int bottom = getHeight() - 25;
                int chartHeight = Math.max(1, bottom - 25);
                int slotWidth = getWidth() / counts.size();
                int barWidth = Math.max(1, slotWidth / 2);

                int index = 0;

                DateTimeFormatter format =
                        DateTimeFormatter.ofPattern("MM-dd");

                for (Map.Entry<LocalDate, Integer> entry :
                        counts.entrySet()) {

                    int count = entry.getValue();

                    int height = (int) (
                            (double) count / max * chartHeight);

                    int x = index * slotWidth
                            + (slotWidth - barWidth) / 2;

                    int y = bottom - height;

                    g.setColor(UIKit.PRIMARY_COLOR);

                    g.fillRoundRect(
                            x, y, barWidth, height, 8, 8);

                    g.setColor(UIKit.TEXT_COLOR);
                    g.setFont(UIKit.SMALL_FONT);

                    g.drawString(
                            String.valueOf(count),
                            x,
                            y - 5);

                    g.drawString(
                            entry.getKey().format(format),
                            index * slotWidth + 3,
                            bottom + 17);

                    index++;
                }

            } finally {
                g.dispose();
            }
        }
    }
}