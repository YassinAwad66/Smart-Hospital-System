package gui;

import exceptions.HospitalException;
import model.Appointment;
import model.AppointmentStatus;
import model.Department;
import model.Doctor;
import model.Patient;
import service.AppointmentService;
import service.DataListener;
import service.PatientService;
import validation.Validator;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Appointments screen: day or week grid, a side card for the selected slot, and the four actions. */
public class AppointmentsPanel extends JPanel implements DataListener {
    private static final DateTimeFormatter NICE = DateTimeFormatter.ofPattern("EEE dd MMM yyyy");
    private static final DateTimeFormatter HOUR = DateTimeFormatter.ofPattern("HH:mm");
    private static final String ALL_DEPARTMENTS = "All departments";
    private static final String ALL_DOCTORS = "All doctors";

    private enum Kind { OFF, PAST, FREE, GAP, BUSY }

    private static final class Cell {
        final Kind kind;
        final LocalDateTime time;
        final Doctor doctor;
        final Appointment appointment;
        final String text;
        final String subText;
        Cell(Kind kind, LocalDateTime time, Doctor doctor, Appointment appointment, String text, String subText) {
            this.kind = kind; this.time = time; this.doctor = doctor;
            this.appointment = appointment; this.text = text; this.subText = subText;
        }
    }

    private final AppointmentService service;
    private final PatientService patients;

    private final JSpinner dateSpinner = dateSpinner(LocalDate.now());
    private final JButton dayButton = new JButton("Day");
    private final JButton weekButton = new JButton("Week");
    private boolean weekView;
    private final JComboBox<Object> departmentBox = new JComboBox<>();
    private final JComboBox<Object> doctorBox = new JComboBox<>();
    private final JLabel summary = new JLabel(" ");
    private final GridModel gridModel = new GridModel();
    private final JTable grid = new JTable(gridModel);
    private final JPanel side = UIKit.createCard(new BorderLayout(0, 12));
    private final JLabel statusLine = new JLabel(" ");
    private boolean loading;

    private final JButton bookButton = new JButton("Book this slot");
    private final JButton rescheduleButton = new JButton("Reschedule");
    private final JButton cancelButton = new JButton("Cancel appointment");
    private final JButton noShowButton = new JButton("Mark no-show");

    public AppointmentsPanel(AppointmentService service, PatientService patients) {
        this.service = service;
        this.patients = patients;
        service.addListener(this);

        setLayout(new BorderLayout(0, 12));
        UIKit.stylePanel(this);
        setBorder(new EmptyBorder(20, 22, 16, 22));

        UIKit.stylePrimaryButton(bookButton);
        UIKit.styleSecondaryButton(rescheduleButton);
        UIKit.styleDangerButton(cancelButton);
        UIKit.styleSecondaryButton(noShowButton);
        summary.setFont(UIKit.SMALL_FONT);
        summary.setForeground(UIKit.SECONDARY_TEXT);
        statusLine.setFont(UIKit.font(12, true));
        statusLine.setForeground(UIKit.SUCCESS_COLOR);

        add(buildTop(), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(14, 0));
        body.setOpaque(false);
        body.add(buildGrid(), BorderLayout.CENTER);
        side.setPreferredSize(new Dimension(288, 0));
        body.add(side, BorderLayout.EAST);
        add(body, BorderLayout.CENTER);
        add(buildLegend(), BorderLayout.SOUTH);

        bookButton.addActionListener(e -> bookDialog());
        rescheduleButton.addActionListener(e -> rescheduleDialog());
        cancelButton.addActionListener(e -> {
            Appointment a = selectedAppointment();
            if (a != null && UIKit.showConfirm(this, "Cancel this appointment? The slot becomes free.")) {
                run(() -> {
                    service.cancel(a.getId());
                    return null;
                }, "Appointment cancelled.");
            }
        });
        noShowButton.addActionListener(e -> {
            Appointment a = selectedAppointment();
            if (a != null && UIKit.showConfirm(this, "Mark this patient as a no-show?")) {
                run(() -> {
                    service.markNoShow(a.getId());
                    return null;
                }, "Marked as no-show.");
            }
        });

        fillDepartments();
        fillDoctors();
        rebuild();
    }

    @Override
    public void onDataChanged() {
        SwingUtilities.invokeLater(this::refresh);
    }

    public void refresh() {
        fillDepartments();
        fillDoctors();
        rebuild();
    }

    private JComponent buildTop() {
        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Appointments Calendar");
        UIKit.styleTitle(title);
        titles.add(title);
        titles.add(Box.createVerticalStrut(3));
        titles.add(summary);

        JPanel toolbar = UIKit.createCard(new BorderLayout(10, 0));
        toolbar.setBorder(new EmptyBorder(10, 14, 10, 14));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        left.setOpaque(false);
        JButton prev = new JButton("‹");
        JButton next = new JButton("›");
        JButton today = new JButton("Today");
        UIKit.styleSecondaryButton(prev);
        UIKit.styleSecondaryButton(next);
        UIKit.styleSecondaryButton(today);
        prev.setBorder(new EmptyBorder(7, 12, 7, 12));
        next.setBorder(new EmptyBorder(7, 12, 7, 12));
        today.setBorder(new EmptyBorder(7, 14, 7, 14));
        prev.addActionListener(e -> shiftDate(-1));
        next.addActionListener(e -> shiftDate(1));
        today.addActionListener(e -> dateSpinner.setValue(toDate(LocalDate.now())));
        dateSpinner.addChangeListener(e -> rebuild());
        dateSpinner.setPreferredSize(new Dimension(168, 36));

        dayButton.addActionListener(e -> { weekView = false; styleViewButtons(); rebuild(); });
        weekButton.addActionListener(e -> { weekView = true; styleViewButtons(); rebuild(); });
        styleViewButtons();

        left.add(prev);
        left.add(dateSpinner);
        left.add(next);
        left.add(today);
        left.add(Box.createHorizontalStrut(8));
        left.add(dayButton);
        left.add(weekButton);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        departmentBox.addActionListener(e -> { if (!loading) { fillDoctors(); rebuild(); } });
        doctorBox.addActionListener(e -> { if (!loading) rebuild(); });
        DefaultListCellRenderer names = new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                                   boolean sel, boolean focus) {
                String text = value instanceof Department d ? d.getName()
                        : value instanceof Doctor d ? d.getName() + " (" + d.getSpecialty() + ")"
                        : String.valueOf(value);
                return super.getListCellRendererComponent(list, text, index, sel, focus);
            }
        };
        departmentBox.setRenderer(names);
        doctorBox.setRenderer(names);
        UIKit.styleComboBox(departmentBox);
        UIKit.styleComboBox(doctorBox);
        departmentBox.setPreferredSize(new Dimension(165, 36));
        doctorBox.setPreferredSize(new Dimension(220, 36));
        right.add(departmentBox);
        right.add(doctorBox);

        toolbar.add(left, BorderLayout.WEST);
        toolbar.add(right, BorderLayout.EAST);

        top.add(titles, BorderLayout.NORTH);
        top.add(toolbar, BorderLayout.CENTER);
        return top;
    }

    private void styleViewButtons() {
        if (!weekView) {
            UIKit.stylePrimaryButton(dayButton);
            UIKit.styleSecondaryButton(weekButton);
        } else {
            UIKit.styleSecondaryButton(dayButton);
            UIKit.stylePrimaryButton(weekButton);
        }
        dayButton.setBorder(new EmptyBorder(7, 15, 7, 15));
        weekButton.setBorder(new EmptyBorder(7, 15, 7, 15));
    }

    private void shiftDate(int steps) {
        dateSpinner.setValue(toDate(selectedDate().plusDays((long) steps * (weekView ? 7 : 1))));
    }

    private void fillDepartments() {
        loading = true;
        Object keep = departmentBox.getSelectedItem();
        departmentBox.removeAllItems();
        departmentBox.addItem(ALL_DEPARTMENTS);
        Object restore = ALL_DEPARTMENTS;
        for (Department d : service.departments()) {
            departmentBox.addItem(d);
            if (keep instanceof Department k && k.getId().equals(d.getId())) restore = d;
        }
        departmentBox.setSelectedItem(restore);
        loading = false;
    }

    private void fillDoctors() {
        loading = true;
        Object keep = doctorBox.getSelectedItem();
        doctorBox.removeAllItems();
        doctorBox.addItem(ALL_DOCTORS);
        Object restore = ALL_DOCTORS;
        Object dep = departmentBox.getSelectedItem();

        Map<String, Doctor> unique = new LinkedHashMap<>();
        if (dep instanceof Department d) {
            for (Doctor doc : service.activeDoctors(d.getId())) {
                if (doc.isActive()) unique.put(doc.getId(), doc);
            }
        } else {
            // Collect active doctors across all departments so "All departments" displays them
            for (Department d : service.departments()) {
                for (Doctor doc : service.activeDoctors(d.getId())) {
                    if (doc.isActive()) unique.put(doc.getId(), doc);
                }
            }
        }

        for (Doctor d : unique.values()) {
            doctorBox.addItem(d);
            if (keep instanceof Doctor k && k.getId().equals(d.getId())) restore = d;
        }
        doctorBox.setSelectedItem(restore);
        loading = false;
    }

    private JComponent buildGrid() {
        UIKit.styleTable(grid);
        grid.setRowHeight(52);
        grid.setShowGrid(false);
        grid.setIntercellSpacing(new Dimension(0, 0));
        grid.setCellSelectionEnabled(true);
        grid.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        grid.setDefaultRenderer(Object.class, new CellRenderer());
        grid.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) updateSide(); });
        grid.getColumnModel().getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) updateSide(); });
        grid.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                Cell c = selectedCell();
                if (e.getClickCount() == 2 && c != null && c.kind == Kind.FREE) bookDialog();
            }
        });
        JScrollPane scroll = new JScrollPane(grid);
        UIKit.styleScrollPane(scroll);

        JPanel card = UIKit.createCard(new BorderLayout());
        card.setBorder(new EmptyBorder(6, 6, 6, 6));
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private final class GridModel extends AbstractTableModel {
        private List<String> columns = List.of("Time");
        private List<LocalTime> times = List.of();
        private Cell[][] cells = new Cell[0][0];

        void set(List<String> columns, List<LocalTime> times, Cell[][] cells) {
            this.columns = columns; this.times = times; this.cells = cells;
            fireTableStructureChanged();
            if (grid.getColumnCount() > 0) {
                grid.getColumnModel().getColumn(0).setMaxWidth(76);
                grid.getColumnModel().getColumn(0).setPreferredWidth(70);
            }
        }
        @Override public int getRowCount() { return times.size(); }
        @Override public int getColumnCount() { return columns.size(); }
        @Override public String getColumnName(int c) { return columns.get(c); }
        @Override public Class<?> getColumnClass(int c) { return Object.class; }
        @Override public Object getValueAt(int r, int c) { return c == 0 ? times.get(r).format(HOUR) : cells[r][c - 1]; }
    }

    private static final class CellRenderer extends DefaultTableCellRenderer {
        private Color accentBar;
        private boolean drawSelected;
        private Cell currentCell;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focus, int row, int column) {
            super.getTableCellRendererComponent(table, "", false, false, row, column);
            accentBar = null;
            drawSelected = false;
            currentCell = null;
            setHorizontalAlignment(CENTER);
            setBorder(new EmptyBorder(0, 8, 0, 8));

            if (!(value instanceof Cell cell)) {
                setText(String.valueOf(value));
                setFont(UIKit.font(12, true));
                setHorizontalAlignment(RIGHT);
                setForeground(UIKit.SECONDARY_TEXT);
                setBackground(UIKit.HEADER_BG);
                setBorder(new EmptyBorder(0, 0, 0, 12));
                return this;
            }
            currentCell = cell;
            drawSelected = selected && (cell.kind == Kind.FREE || cell.kind == Kind.BUSY);

            switch (cell.kind) {
                case FREE -> {
                    setBackground(new Color(0x112C29));
                    setForeground(UIKit.SUCCESS_COLOR);
                    accentBar = new Color(52, 211, 153, 120);
                    setFont(UIKit.font(12, true));
                    setText("+ Free");
                }
                case BUSY -> {
                    AppointmentStatus st = cell.appointment.getStatus();
                    setBackground(statusBg(st));
                    setForeground(Color.WHITE);
                    accentBar = statusAccent(st);
                    setFont(UIKit.font(12, false));
                    if (!cell.text.isEmpty()) {
                        setText("<html><center><b>" + UIKit.escapeHtml(cell.text)
                                + "</b><br><span style='color:#CBD5E1;font-size:10px;'>"
                                + UIKit.escapeHtml(cell.subText) + "</span></center></html>");
                    } else {
                        setText("");
                    }
                }
                case PAST -> {
                    setBackground(new Color(0x131C2E));
                    setForeground(UIKit.MUTED_TEXT);
                    setFont(UIKit.font(11, false));
                    setText("past");
                }
                case GAP -> {
                    setBackground(new Color(0x141F32));
                    setText("");
                }
                default -> {
                    setBackground(new Color(0x0E1624));
                    setText("");
                }
            }
            return this;
        }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g2.setColor(new Color(0x23334B));
            g2.drawLine(0, 0, w, 0);
            g2.drawLine(0, 0, 0, h);
            if (currentCell != null && accentBar != null && currentCell.kind != Kind.OFF) {
                g2.setColor(accentBar);
                g2.fillRoundRect(2, 4, 4, Math.max(0, h - 8), 4, 4);
            }
            if (drawSelected) {
                g2.setColor(UIKit.ACCENT_COLOR);
                g2.setStroke(new BasicStroke(2.2f));
                g2.drawRoundRect(2, 2, w - 5, h - 5, 6, 6);
            }
            g2.dispose();
        }
    }

    private static Color statusBg(AppointmentStatus s) {
        return switch (s) {
            case BOOKED -> new Color(0x172D50);
            case CHECKED_IN -> new Color(0x3A2B14);
            case IN_PROGRESS -> new Color(0x2D1E4D);
            case COMPLETED -> new Color(0x13352D);
            default -> new Color(0x2A1F2B);
        };
    }

    private static Color statusAccent(AppointmentStatus s) {
        return switch (s) {
            case BOOKED -> UIKit.ACCENT_COLOR;
            case CHECKED_IN -> UIKit.WARNING_COLOR;
            case IN_PROGRESS -> UIKit.VIOLET_COLOR;
            case COMPLETED -> UIKit.SUCCESS_COLOR;
            default -> UIKit.ERROR_COLOR;
        };
    }

    private JComponent buildLegend() {
        JPanel legend = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        legend.setOpaque(false);
        legend.add(swatch("Free slot", UIKit.SUCCESS_COLOR));
        legend.add(swatch("Booked", statusAccent(AppointmentStatus.BOOKED)));
        legend.add(swatch("Checked in", statusAccent(AppointmentStatus.CHECKED_IN)));
        legend.add(swatch("In progress", statusAccent(AppointmentStatus.IN_PROGRESS)));
        legend.add(swatch("Completed", statusAccent(AppointmentStatus.COMPLETED)));
        legend.add(swatch("Not working", UIKit.MUTED_TEXT));
        return legend;
    }

    private JComponent swatch(String text, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(UIKit.font(12, false));
        l.setForeground(UIKit.SECONDARY_TEXT);
        l.setIconTextGap(6);
        l.setIcon(new Icon() {
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UIKit.withAlpha(color, 55));
                g2.fillRoundRect(x, y + 1, 14, 14, 5, 5);
                g2.setColor(color);
                g2.drawRoundRect(x, y + 1, 14, 14, 5, 5);
                g2.fillOval(x + 4, y + 5, 6, 6);
                g2.dispose();
            }
            @Override public int getIconWidth() { return 14; }
            @Override public int getIconHeight() { return 16; }
        });
        return l;
    }

    private void rebuild() {
        if (loading) return;
        LocalDate date = selectedDate();
        boolean week = weekView;

        List<Doctor> shown = new ArrayList<>();
        Object pick = doctorBox.getSelectedItem();
        if (pick instanceof Doctor d) {
            shown.add(d);
        } else if (week) {
            if (doctorBox.getItemCount() > 1) shown.add((Doctor) doctorBox.getItemAt(1));
        } else {
            for (int i = 1; i < doctorBox.getItemCount(); i++) shown.add((Doctor) doctorBox.getItemAt(i));
        }

        if (shown.isEmpty()) {
            gridModel.set(List.of("Time"), List.of(), new Cell[0][0]);
            summary.setText("No active doctors to show");
            updateSide();
            return;
        }

        int step = 0;
        LocalTime first = LocalTime.MAX, last = LocalTime.MIN;
        for (Doctor d : shown) {
            step = gcd(step, d.getSlotMinutes());
            step = gcd(step, d.getStartTime().getHour() * 60 + d.getStartTime().getMinute());
            step = gcd(step, d.getEndTime().getHour() * 60 + d.getEndTime().getMinute());
            if (d.getStartTime().isBefore(first)) first = d.getStartTime();
            if (d.getEndTime().isAfter(last)) last = d.getEndTime();
        }
        step = Math.max(step, 5);
        List<LocalTime> times = new ArrayList<>();
        for (LocalTime t = first; t.isBefore(last); t = t.plusMinutes(step)) times.add(t);

        List<String> columns = new ArrayList<>(List.of("Time"));
        List<Doctor> columnDoctor = new ArrayList<>();
        List<LocalDate> columnDate = new ArrayList<>();
        if (week) {
            LocalDate monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            for (int i = 0; i < 7; i++) {
                LocalDate day = monday.plusDays(i);
                columns.add(day.format(DateTimeFormatter.ofPattern("EEE dd")));
                columnDoctor.add(shown.get(0));
                columnDate.add(day);
            }
        } else {
            for (Doctor d : shown) {
                columns.add(d.getName());
                columnDoctor.add(d);
                columnDate.add(date);
            }
        }

        Cell[][] cells = new Cell[times.size()][columnDoctor.size()];
        int booked = 0, free = 0;
        for (int c = 0; c < columnDoctor.size(); c++) {
            Doctor d = columnDoctor.get(c);
            LocalDate day = columnDate.get(c);
            List<Appointment> list = service.forDoctor(d.getId());
            for (int r = 0; r < times.size(); r++) {
                cells[r][c] = makeCell(d, LocalDateTime.of(day, times.get(r)), list, step);
                if (cells[r][c].kind == Kind.FREE) free++;
                if (cells[r][c].kind == Kind.BUSY && !cells[r][c].text.isEmpty()) booked++;
            }
        }
        gridModel.set(columns, times, cells);
        grid.clearSelection();

        String range = week ? "Week of " + columnDate.get(0).format(NICE) : date.format(NICE);
        summary.setText(range + "   •   " + booked + " booked   •   " + free + " free slots");
        updateSide();
    }

    private Cell makeCell(Doctor d, LocalDateTime t, List<Appointment> list, int step) {
        LocalTime time = t.toLocalTime();
        boolean works = d.isActive() && d.getWorkingDays().contains(t.getDayOfWeek())
                && !time.isBefore(d.getStartTime()) && time.isBefore(d.getEndTime());
        if (!works) return new Cell(Kind.OFF, t, d, null, "", "");
        for (Appointment a : list) {
            if (!a.getStartTime().isAfter(t) && t.isBefore(a.getEndTime())) {
                boolean firstRow = !a.getStartTime().isBefore(t) && a.getStartTime().isBefore(t.plusMinutes(step));
                Patient p = patients.findById(a.getPatientId());
                String name = firstRow ? (p == null ? a.getPatientId() : p.getName()) : "";
                String statusText = firstRow ? a.getStatus().name().replace('_', ' ').toLowerCase() : "";
                return new Cell(Kind.BUSY, t, d, a, name, statusText);
            }
        }
        boolean slotStart = java.time.Duration.between(d.getStartTime(), time).toMinutes() % d.getSlotMinutes() == 0
                && d.worksAt(t);
        if (!slotStart) return new Cell(Kind.GAP, t, d, null, "", "");
        if (!t.isAfter(LocalDateTime.now())) return new Cell(Kind.PAST, t, d, null, "", "");
        return new Cell(Kind.FREE, t, d, null, "", "");
    }

    private static int gcd(int a, int b) { return b == 0 ? a : gcd(b, a % b); }

    private Cell selectedCell() {
        int r = grid.getSelectedRow(), c = grid.getSelectedColumn();
        if (r < 0 || c < 1) return null;
        Object v = grid.getValueAt(r, c);
        return v instanceof Cell cell ? cell : null;
    }

    private Appointment selectedAppointment() {
        Cell c = selectedCell();
        return c == null ? null : c.appointment;
    }

    private void updateSide() {
        side.removeAll();
        side.setLayout(new BorderLayout(0, 12));
        side.setBorder(new EmptyBorder(18, 18, 18, 18));
        Cell c = selectedCell();
        boolean free = c != null && c.kind == Kind.FREE;
        Appointment a = c == null ? null : c.appointment;

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));

        JLabel slotTitle = new JLabel("SELECTED SLOT");
        slotTitle.setFont(UIKit.font(10, true));
        slotTitle.setForeground(UIKit.MUTED_TEXT);
        slotTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        info.add(slotTitle);
        info.add(Box.createVerticalStrut(10));

        if (c == null || (c.kind != Kind.FREE && c.kind != Kind.BUSY)) {
            JComponent ic = UIKit.createIconBadge(UIKit.Glyph.APPOINTMENTS, UIKit.SECONDARY_TEXT,
                    new Color(148, 163, 184, 24), 46);
            ic.setAlignmentX(Component.LEFT_ALIGNMENT);
            info.add(ic);
            info.add(Box.createVerticalStrut(12));
            JLabel hint = new JLabel("<html><div style='width:185px;'>Click a green <b>+ Free</b> slot to book, or click any appointment block to reschedule or cancel.</div></html>");
            hint.setFont(UIKit.BODY_FONT);
            hint.setForeground(UIKit.SECONDARY_TEXT);
            hint.setAlignmentX(Component.LEFT_ALIGNMENT);
            info.add(hint);
        } else {
            JLabel docName = new JLabel(c.doctor.getName());
            docName.setFont(UIKit.font(17, true));
            docName.setForeground(UIKit.TEXT_COLOR);
            docName.setAlignmentX(Component.LEFT_ALIGNMENT);
            info.add(docName);

            JLabel spec = new JLabel(c.doctor.getSpecialty());
            spec.setFont(UIKit.SMALL_FONT);
            spec.setForeground(UIKit.SECONDARY_TEXT);
            spec.setAlignmentX(Component.LEFT_ALIGNMENT);
            info.add(spec);
            info.add(Box.createVerticalStrut(10));

            LocalDateTime when = a == null ? c.time : a.getStartTime();
            JLabel timeBadge = UIKit.createBadge(when.format(NICE) + "  •  " + when.format(HOUR),
                    UIKit.ACCENT_COLOR, UIKit.withAlpha(UIKit.ACCENT_COLOR, 34));
            timeBadge.setAlignmentX(Component.LEFT_ALIGNMENT);
            info.add(timeBadge);
            info.add(Box.createVerticalStrut(12));

            if (free) {
                JLabel avail = UIKit.createBadge(c.doctor.getSlotMinutes() + " min slot • Available",
                        UIKit.SUCCESS_COLOR, UIKit.withAlpha(UIKit.SUCCESS_COLOR, 34));
                avail.setAlignmentX(Component.LEFT_ALIGNMENT);
                info.add(avail);
            } else {
                Patient p = patients.findById(a.getPatientId());
                JLabel pName = new JLabel(p == null ? a.getPatientId() : p.getName());
                pName.setFont(UIKit.font(15, true));
                pName.setForeground(UIKit.TEXT_COLOR);
                pName.setAlignmentX(Component.LEFT_ALIGNMENT);
                info.add(pName);
                JLabel pMeta = new JLabel(a.getPatientId() + (p == null ? "" : "  •  " + p.getPhone()));
                pMeta.setFont(UIKit.SMALL_FONT);
                pMeta.setForeground(UIKit.SECONDARY_TEXT);
                pMeta.setAlignmentX(Component.LEFT_ALIGNMENT);
                info.add(pMeta);
                info.add(Box.createVerticalStrut(10));

                Color ac = statusAccent(a.getStatus());
                JLabel badge = UIKit.createBadge(a.getStatus().name().replace('_', ' '), ac, UIKit.withAlpha(ac, 42));
                badge.setAlignmentX(Component.LEFT_ALIGNMENT);
                info.add(badge);
            }
        }
        side.add(info, BorderLayout.NORTH);

        bookButton.setEnabled(free);
        rescheduleButton.setEnabled(a != null && a.getStatus() == AppointmentStatus.BOOKED);
        cancelButton.setEnabled(a != null && a.getStatus().canMoveTo(AppointmentStatus.CANCELLED));
        noShowButton.setEnabled(a != null && a.getStatus().canMoveTo(AppointmentStatus.NO_SHOW));

        JPanel buttons = new JPanel(new GridLayout(4, 1, 0, 8));
        buttons.setOpaque(false);
        buttons.add(bookButton);
        buttons.add(rescheduleButton);
        buttons.add(noShowButton);
        buttons.add(cancelButton);

        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.setOpaque(false);
        south.add(statusLine, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.CENTER);
        side.add(south, BorderLayout.SOUTH);
        side.revalidate();
        side.repaint();
    }

    private void run(Supplier<String> action, String success) {
        try {
            String refused = action.get();
            if (refused != null) {
                UIKit.showError(this, refused);
                statusLine.setText(" ");
            } else {
                statusLine.setText(success);
            }
        } catch (HospitalException e) {
            UIKit.showError(this, e.getMessage());
        }
    }

    private void bookDialog() {
        Cell cell = selectedCell();
        if (cell == null || cell.kind != Kind.FREE) return;
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), "Book appointment",
                Dialog.ModalityType.APPLICATION_MODAL);

        JTextField search = new JTextField();
        JPanel searchBox = UIKit.createSearchField(search, "Search active patients by ID, name or phone");
        DefaultListModel<Patient> found = new DefaultListModel<>();
        JList<Patient> list = new JList<>(found);
        UIKit.styleList(list);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                Patient p = (Patient) v;
                JLabel lbl = (JLabel) super.getListCellRendererComponent(l,
                        p.getId() + "   •   " + p.getName() + "   •   " + p.getPhone(), i, s, f);
                lbl.setBorder(new EmptyBorder(0, 12, 0, 12));
                return lbl;
            }
        });
        Runnable fill = () -> {
            found.clear();
            for (Patient p : patients.search(search.getText())) if (p.isActive()) found.addElement(p);
        };
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { fill.run(); }
            @Override public void removeUpdate(DocumentEvent e) { fill.run(); }
            @Override public void changedUpdate(DocumentEvent e) { fill.run(); }
        });
        fill.run();

        JLabel error = new JLabel(" ");
        error.setFont(UIKit.font(12, true));
        error.setForeground(UIKit.ERROR_COLOR);

        JButton confirm = new JButton("Confirm Booking");
        JButton cancel = new JButton("Cancel");
        UIKit.stylePrimaryButton(confirm);
        UIKit.styleSecondaryButton(cancel);
        cancel.addActionListener(e -> dialog.dispose());
        confirm.addActionListener(e -> {
            Patient p = list.getSelectedValue();
            String problem = Validator.required(p == null ? null : p.getId(), "Patient");
            if (problem != null) { error.setText("Select a patient from the list."); return; }
            try {
                service.book(p.getId(), cell.doctor.getId(), cell.time);
                statusLine.setText("Booked " + p.getName() + " at " + cell.time.format(HOUR) + ".");
                dialog.dispose();
            } catch (HospitalException | IllegalArgumentException ex) {
                error.setText(ex.getMessage());
            }
        });

        JPanel root = UIKit.createGradientPanel();
        root.setLayout(new BorderLayout(0, 12));
        root.setBorder(new EmptyBorder(20, 22, 18, 22));

        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        JLabel t = new JLabel("Book Appointment");
        UIKit.styleHeading(t);
        JLabel meta = new JLabel(cell.doctor.getName() + " (" + cell.doctor.getSpecialty() + ")  •  "
                + cell.time.format(NICE) + " at " + cell.time.format(HOUR));
        meta.setFont(UIKit.font(12, true));
        meta.setForeground(UIKit.ACCENT_COLOR);
        head.add(t);
        head.add(Box.createVerticalStrut(4));
        head.add(meta);

        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setOpaque(false);
        center.add(searchBox, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(list);
        UIKit.styleScrollPane(scroll);
        scroll.setPreferredSize(new Dimension(440, 210));
        center.add(scroll, BorderLayout.CENTER);

        JPanel foot = new JPanel(new BorderLayout(0, 8));
        foot.setOpaque(false);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(cancel);
        buttons.add(confirm);
        foot.add(error, BorderLayout.NORTH);
        foot.add(buttons, BorderLayout.SOUTH);

        root.add(head, BorderLayout.NORTH);
        root.add(center, BorderLayout.CENTER);
        root.add(foot, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        UIKit.bindEscape(dialog);
        dialog.getRootPane().setDefaultButton(confirm);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void rescheduleDialog() {
        Appointment a = selectedAppointment();
        if (a == null || a.getStatus() != AppointmentStatus.BOOKED) return;
        Doctor doctor = service.findDoctor(a.getDoctorId());
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), "Reschedule appointment",
                Dialog.ModalityType.APPLICATION_MODAL);

        JSpinner day = dateSpinner(a.getStartTime().toLocalDate().isBefore(LocalDate.now())
                ? LocalDate.now() : a.getStartTime().toLocalDate());
        JComboBox<LocalDateTime> slots = new JComboBox<>();
        UIKit.styleComboBox(slots);
        slots.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(l,
                        v == null ? "No free slots on this day" : ((LocalDateTime) v).format(HOUR), i, s, f);
                lbl.setBorder(new EmptyBorder(4, 10, 4, 10));
                return lbl;
            }
        });
        Runnable fill = () -> {
            slots.removeAllItems();
            for (LocalDateTime t : service.freeSlots(a.getDoctorId(), toLocal(day.getValue()))) slots.addItem(t);
        };
        day.addChangeListener(e -> fill.run());
        fill.run();

        JLabel error = new JLabel(" ");
        error.setFont(UIKit.font(12, true));
        error.setForeground(UIKit.ERROR_COLOR);

        JButton confirm = new JButton("Move Appointment");
        JButton cancel = new JButton("Cancel");
        UIKit.stylePrimaryButton(confirm);
        UIKit.styleSecondaryButton(cancel);
        cancel.addActionListener(e -> dialog.dispose());
        confirm.addActionListener(e -> {
            LocalDateTime chosen = (LocalDateTime) slots.getSelectedItem();
            String problem = Validator.firstError(
                    Validator.required(chosen == null ? null : chosen.toString(), "New time"),
                    chosen == null ? null : Validator.future(chosen, "New time"));
            if (problem != null) {
                error.setText(problem.equals("New time is required.")
                        ? "No free slot chosen. Try another day." : problem);
                return;
            }
            try {
                service.reschedule(a.getId(), chosen);
                statusLine.setText("Moved to " + chosen.format(NICE) + " " + chosen.format(HOUR) + ".");
                dialog.dispose();
            } catch (HospitalException | IllegalStateException ex) {
                error.setText(ex.getMessage());
            }
        });

        JPanel root = UIKit.createGradientPanel();
        root.setLayout(new BorderLayout(0, 12));
        root.setBorder(new EmptyBorder(20, 22, 18, 22));

        Patient pat = patients.findById(a.getPatientId());
        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL; g.weightx = 1; g.gridx = 0;
        g.gridy = 0; g.insets = new Insets(0, 0, 2, 0);
        JLabel t = new JLabel("Reschedule " + (pat == null ? a.getPatientId() : pat.getName()));
        UIKit.styleHeading(t);
        body.add(t, g);
        g.gridy = 1; g.insets = new Insets(0, 0, 14, 0);
        JLabel nowLbl = new JLabel("Currently: " + a.getStartTime().format(NICE) + " at " + a.getStartTime().format(HOUR)
                + (doctor == null ? "" : "  (" + doctor.getName() + ")"));
        UIKit.styleSecondaryLabel(nowLbl);
        body.add(nowLbl, g);
        g.gridy = 2; g.insets = new Insets(0, 0, 4, 0);
        JLabel dLbl = new JLabel("New date"); dLbl.setFont(UIKit.font(12, true)); dLbl.setForeground(UIKit.SECONDARY_TEXT);
        body.add(dLbl, g);
        g.gridy = 3; g.insets = new Insets(0, 0, 12, 0);
        body.add(day, g);
        g.gridy = 4; g.insets = new Insets(0, 0, 4, 0);
        JLabel sLbl = new JLabel("New time (free slots only)"); sLbl.setFont(UIKit.font(12, true)); sLbl.setForeground(UIKit.SECONDARY_TEXT);
        body.add(sLbl, g);
        g.gridy = 5; g.insets = new Insets(0, 0, 4, 0);
        body.add(slots, g);

        JPanel foot = new JPanel(new BorderLayout(0, 8));
        foot.setOpaque(false);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(cancel);
        buttons.add(confirm);
        foot.add(error, BorderLayout.NORTH);
        foot.add(buttons, BorderLayout.SOUTH);

        root.add(body, BorderLayout.CENTER);
        root.add(foot, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        UIKit.bindEscape(dialog);
        dialog.getRootPane().setDefaultButton(confirm);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(410, 0));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private static JSpinner dateSpinner(LocalDate initial) {
        JSpinner s = new JSpinner(new SpinnerDateModel(toDate(initial), null, null, java.util.Calendar.DAY_OF_MONTH));
        s.setEditor(new JSpinner.DateEditor(s, "EEE dd MMM yyyy"));
        UIKit.styleSpinner(s);
        return s;
    }

    private LocalDate selectedDate() { return toLocal(dateSpinner.getValue()); }

    private static LocalDate toLocal(Object date) {
        return ((Date) date).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private static Date toDate(LocalDate d) {
        return Date.from(d.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant());
    }
}
