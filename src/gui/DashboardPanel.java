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
    private final JLabel appointmentsCount = new JLabel("0");
    private final JLabel completedCount = new JLabel("0");
    private final JLabel revenue = new JLabel("0.00");
    private final JLabel lowStockCount = new JLabel("0");
    private final JLabel scheduleBadge = UIKit.createBadge("0 today", UIKit.ACCENT_COLOR,
            UIKit.withAlpha(UIKit.ACCENT_COLOR, 34));
    private final DefaultListModel<MedicationItem> stockModel = new DefaultListModel<>();
    private final WeeklyChart weeklyChart = new WeeklyChart();
    private final DefaultTableModel scheduleModel = new DefaultTableModel(
            new String[]{"Patient ID", "Doctor ID", "Time", "Status"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };

    private record MedicationItem(String name, int stock, boolean isEmpty) {}

    public DashboardPanel(DashboardService dashboardService) {
        this.dashboardService = Objects.requireNonNull(dashboardService);
        setLayout(new BorderLayout(0, 16));
        setBorder(new EmptyBorder(20, 22, 20, 22));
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
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Overview");
        UIKit.styleTitle(title);
        JLabel sub = new JLabel("Live operational snapshot of today's appointments, revenue, and stock alerts.");
        UIKit.styleSecondaryLabel(sub);
        titles.add(title);
        titles.add(Box.createVerticalStrut(3));
        titles.add(sub);

        JButton refresh = new JButton("Refresh");
        UIKit.stylePrimaryButton(refresh);
        refresh.setIcon(UIKit.createGlyphIcon(UIKit.Glyph.REFRESH, Color.WHITE, 15));
        refresh.setIconTextGap(7);
        refresh.addActionListener(event -> refreshDashboard());

        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        header.add(titles, BorderLayout.LINE_START);
        JPanel btnWrap = new JPanel(new GridBagLayout());
        btnWrap.setOpaque(false);
        btnWrap.add(refresh);
        header.add(btnWrap, BorderLayout.LINE_END);
        return header;
    }

    private JPanel createStats() {
        JPanel cards = new JPanel(new GridLayout(1, 4, 14, 0));
        cards.setOpaque(false);
        cards.add(UIKit.createKpiCard("Today's appointments", appointmentsCount,
                UIKit.ACCENT_COLOR, UIKit.Glyph.APPOINTMENTS));
        cards.add(UIKit.createKpiCard("Completed visits", completedCount,
                UIKit.SUCCESS_COLOR, UIKit.Glyph.CHECK));
        cards.add(UIKit.createKpiCard("Today's revenue", revenue,
                UIKit.VIOLET_COLOR, UIKit.Glyph.WALLET));
        cards.add(UIKit.createKpiCard("Low stock items", lowStockCount,
                UIKit.WARNING_COLOR, UIKit.Glyph.ALERT));
        return cards;
    }

    private JPanel createContent() {
        JTable schedule = new JTable(scheduleModel);
        UIKit.styleTable(schedule);
        schedule.setAutoCreateRowSorter(true);
        schedule.getColumnModel().getColumn(3).setCellRenderer(UIKit.createStatusBadgeRenderer());
        schedule.getAccessibleContext().setAccessibleName("Today's schedule");

        JList<MedicationItem> stock = new JList<>(stockModel);
        stock.setOpaque(false);
        stock.setBackground(UIKit.SURFACE_COLOR);
        stock.setSelectionBackground(UIKit.SURFACE_HOVER);
        stock.setFixedCellHeight(44);
        stock.setCellRenderer((list, item, index, selected, focus) -> {
            JPanel row = new JPanel(new BorderLayout(10, 0));
            row.setOpaque(true);
            row.setBackground(selected ? UIKit.SURFACE_HOVER
                    : index % 2 == 0 ? UIKit.SURFACE_COLOR : new Color(0x1C2B42));
            row.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0x24344D)),
                    new EmptyBorder(6, 12, 6, 12)));
            if (item.isEmpty()) {
                JLabel ok = new JLabel(item.name());
                ok.setFont(UIKit.BODY_FONT);
                ok.setForeground(UIKit.SUCCESS_COLOR);
                ok.setIcon(UIKit.createGlyphIcon(UIKit.Glyph.CHECK, UIKit.SUCCESS_COLOR, 15));
                ok.setIconTextGap(8);
                row.add(ok, BorderLayout.CENTER);
            } else {
                JLabel name = new JLabel(item.name());
                name.setFont(UIKit.font(13, true));
                name.setForeground(UIKit.TEXT_COLOR);
                boolean out = item.stock() <= 0;
                Color fg = out ? UIKit.ERROR_COLOR : UIKit.WARNING_COLOR;
                JLabel pill = UIKit.createBadge(out ? "Out of stock" : item.stock() + " left",
                        fg, UIKit.withAlpha(fg, 40));
                row.add(name, BorderLayout.CENTER);
                row.add(pill, BorderLayout.EAST);
            }
            return row;
        });
        stock.getAccessibleContext().setAccessibleName("Low stock medications");

        JPanel rightColumn = new JPanel(new GridLayout(2, 1, 0, 14));
        rightColumn.setOpaque(false);
        rightColumn.add(createSection("Weekly appointments", "Last 7 days", weeklyChart, null));
        rightColumn.add(createSection("Low stock medications", "Needs reorder attention", scroll(stock), null));

        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridy = 0;
        constraints.weightx = 0.60;
        constraints.weighty = 1;
        constraints.fill = GridBagConstraints.BOTH;
        constraints.insets = new Insets(0, 0, 0, 14);
        content.add(createSection("Today's schedule", "Scheduled patient visits",
                scroll(schedule), scheduleBadge), constraints);

        constraints.gridx = 1;
        constraints.weightx = 0.40;
        constraints.insets = new Insets(0, 0, 0, 0);
        content.add(rightColumn, constraints);
        return content;
    }

    private JPanel createSection(String title, String subtitle, JComponent content, JComponent badge) {
        JPanel head = new JPanel(new BorderLayout(8, 0));
        head.setOpaque(false);
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel heading = new JLabel(title);
        heading.setFont(UIKit.font(15, true));
        heading.setForeground(UIKit.TEXT_COLOR);
        JLabel sub = new JLabel(subtitle);
        sub.setFont(UIKit.font(11, false));
        sub.setForeground(UIKit.SECONDARY_TEXT);
        titles.add(heading);
        titles.add(Box.createVerticalStrut(2));
        titles.add(sub);
        head.add(titles, BorderLayout.WEST);
        if (badge != null) {
            JPanel wrap = new JPanel(new GridBagLayout());
            wrap.setOpaque(false);
            wrap.add(badge);
            head.add(wrap, BorderLayout.EAST);
        }

        JPanel card = UIKit.createCard(new BorderLayout(0, 12));
        card.add(head, BorderLayout.NORTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JScrollPane scroll(JComponent content) {
        JScrollPane scroll = new JScrollPane(content);
        if (content instanceof JTable table) scroll.setColumnHeaderView(table.getTableHeader());
        UIKit.styleScrollPane(scroll);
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

            var stockRows = new ArrayList<MedicationItem>();
            for (Medication medication : dashboardService.lowStockMedications()) {
                stockRows.add(new MedicationItem(medication.getName(), medication.getStock(), false));
            }

            appointmentsCount.setText(appointments);
            completedCount.setText(completed);
            revenue.setText(totalRevenue);
            lowStockCount.setText(lowStock);
            scheduleBadge.setText(scheduleRows.size() + " today");

            scheduleModel.setRowCount(0);
            scheduleRows.forEach(scheduleModel::addRow);

            stockModel.clear();
            if (stockRows.isEmpty()) {
                stockModel.addElement(new MedicationItem("All medications are well stocked.", 0, true));
            } else {
                stockModel.addAll(stockRows);
            }
            weeklyChart.setCounts(weeklyCounts);
        } catch (RuntimeException failure) {
            UIKit.showError(this, "Could not refresh the dashboard. " + failure.getMessage());
        }
    }

    private static final class WeeklyChart extends JPanel {
        private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("dd/MM");
        private SortedMap<LocalDate, Integer> counts = new TreeMap<>();

        WeeklyChart() {
            setOpaque(false);
            setPreferredSize(new Dimension(230, 140));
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
                chart.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                chart.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
                chart.setFont(UIKit.SMALL_FONT);
                if (counts.isEmpty()) {
                    chart.setColor(UIKit.SECONDARY_TEXT);
                    String msg = "No appointment data yet.";
                    FontMetrics fm = chart.getFontMetrics();
                    chart.drawString(msg, (getWidth() - fm.stringWidth(msg)) / 2, getHeight() / 2);
                    return;
                }

                int leftPad = 10, rightPad = 10, topPad = 24, bottomPad = 26;
                int chartW = getWidth() - leftPad - rightPad;
                int chartH = getHeight() - topPad - bottomPad;
                int baseline = topPad + chartH;
                if (chartW < 20 || chartH < 24) return;

                int peak = counts.values().stream().mapToInt(Integer::intValue).max().orElse(0);

                // Subtle dashed horizontal gridlines
                Stroke dashed = new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0, new float[]{3, 4}, 0);
                chart.setStroke(dashed);
                chart.setColor(new Color(148, 163, 184, 34));
                for (int i = 1; i <= 3; i++) {
                    int gy = baseline - (chartH * i / 3);
                    chart.drawLine(leftPad, gy, getWidth() - rightPad, gy);
                }

                // Baseline
                chart.setStroke(new BasicStroke(1f));
                chart.setColor(UIKit.BORDER_COLOR);
                chart.drawLine(leftPad, baseline, getWidth() - rightPad, baseline);

                int slotWidth = chartW / counts.size();
                int barWidth = Math.min(34, Math.max(10, (int) (slotWidth * 0.56)));
                int center = leftPad + slotWidth / 2;
                LocalDate today = LocalDate.now();

                for (Map.Entry<LocalDate, Integer> entry : counts.entrySet()) {
                    int count = entry.getValue();
                    boolean isToday = entry.getKey().equals(today);
                    int height = peak == 0 ? 0 : (int) Math.round((double) count / peak * (chartH - 4));
                    if (count > 0 && height < 6) height = 6;

                    int bx = center - barWidth / 2;
                    int by = baseline - height;
                    if (height > 0) {
                        Color cTop = isToday ? UIKit.ACCENT_COLOR : UIKit.PRIMARY_HOVER;
                        Color cBot = isToday ? UIKit.PRIMARY_COLOR : new Color(0x1E3A8A);
                        chart.setPaint(new GradientPaint(0, by, cTop, 0, baseline, cBot));
                        chart.fillRoundRect(bx, by, barWidth, height, 8, 8);
                    } else {
                        chart.setColor(new Color(148, 163, 184, 55));
                        chart.fillRoundRect(bx, baseline - 3, barWidth, 3, 3, 3);
                    }

                    chart.setFont(UIKit.font(11, isToday || count > 0));
                    chart.setColor(isToday ? UIKit.ACCENT_COLOR : UIKit.TEXT_COLOR);
                    drawCentered(chart, Integer.toString(count), center, by - 7, slotWidth);

                    chart.setFont(UIKit.font(11, isToday));
                    chart.setColor(isToday ? UIKit.TEXT_COLOR : UIKit.SECONDARY_TEXT);
                    drawCentered(chart, entry.getKey().format(DAY_FORMAT), center, baseline + 17, slotWidth);
                    center += slotWidth;
                }
            } finally {
                chart.dispose();
            }
        }

        private void drawCentered(Graphics2D chart, String text, int center, int y, int slotWidth) {
            int textWidth = chart.getFontMetrics().stringWidth(text);
            if (textWidth <= slotWidth + 6) chart.drawString(text, center - textWidth / 2, y);
        }
    }
}
