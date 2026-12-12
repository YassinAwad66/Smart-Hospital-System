package gui;

import model.Appointment;
import model.AppointmentStatus;
import model.Department;
import model.Doctor;
import exceptions.HospitalException;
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
import java.util.List;
import java.util.function.Supplier;

/** Appointments screen: day or week grid, a side card for the selected slot, and the four actions. */
public class AppointmentsPanel extends JPanel implements DataListener {
    private static final DateTimeFormatter NICE = DateTimeFormatter.ofPattern("EEE dd MMM yyyy");
    private static final DateTimeFormatter HOUR = DateTimeFormatter.ofPattern("HH:mm");
    private static final String ALL_DEPARTMENTS = "All departments";
    private static final String ALL_DOCTORS = "All doctors";

    private enum Kind { OFF, PAST, FREE, GAP, BUSY }

    /** One square of the grid. */
    private static final class Cell {
        final Kind kind;
        final LocalDateTime time;
        final Doctor doctor;
        final Appointment appointment;   // only for BUSY
        final String text;               // shown in the square
        Cell(Kind kind, LocalDateTime time, Doctor doctor, Appointment appointment, String text) {
            this.kind = kind; this.time = time; this.doctor = doctor;
            this.appointment = appointment; this.text = text;
        }
    }

    private final AppointmentService service;
    private final PatientService patients;

    private final JSpinner dateSpinner = dateSpinner(LocalDate.now());
    private final JButton dayButton = styledButton("Day", false);
    private final JButton weekButton = styledButton("Week", false);
    private boolean weekView;
    private final JComboBox<Object> departmentBox = new JComboBox<>();
    private final JComboBox<Object> doctorBox = new JComboBox<>();
    private final JLabel summary = styledLabel(" ", 13, false, UIKit.SECONDARY_TEXT);
    private final GridModel gridModel = new GridModel();
    private final JTable grid = new JTable(gridModel);
    private final JPanel side = styledCard();
    private final JLabel statusLine = styledLabel(" ", 12, true, UIKit.ACCENT_COLOR);
    private boolean loading;

    private final JButton bookButton = styledButton("Book this slot", false);
    private final JButton rescheduleButton = styledButton("Reschedule", false);
    private final JButton cancelButton = styledButton("Cancel appointment", false);
    private final JButton noShowButton = styledButton("Mark no-show", false);

    public AppointmentsPanel(AppointmentService service, PatientService patients) {
        this.service = service;
        this.patients = patients;
        service.addListener(this);

        setLayout(new BorderLayout(0, 12));
        UIKit.stylePanel(this);
        setBorder(new EmptyBorder(20, 24, 20, 24));
        add(buildTop(), BorderLayout.NORTH);
        add(buildGrid(), BorderLayout.CENTER);
        side.setPreferredSize(new Dimension(280, 0));
        add(side, BorderLayout.EAST);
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

    /** Re-reads doctors and appointments (used after any change). */
    public void refresh() {
        fillDepartments();
        fillDoctors();
        rebuild();
    }

    // ------------------------------------------------------------------ top bar
    private JComponent buildTop() {
        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);

        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        titles.add(styledLabel("Appointments", 26, true, UIKit.TEXT_COLOR));
        titles.add(summary);

        JPanel tools = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        tools.setOpaque(false);
        JButton prev = styledButton("<", false);
        JButton next = styledButton(">", false);
        JButton today = styledButton("Today", false);
        prev.addActionListener(e -> shiftDate(-1));
        next.addActionListener(e -> shiftDate(1));
        today.addActionListener(e -> dateSpinner.setValue(toDate(LocalDate.now())));
        dateSpinner.addChangeListener(e -> rebuild());
        dateSpinner.setPreferredSize(new Dimension(150, 36));

        dayButton.addActionListener(e -> { weekView = false; styleViewButtons(); rebuild(); });
        weekButton.addActionListener(e -> { weekView = true; styleViewButtons(); rebuild(); });
        styleViewButtons();

        departmentBox.addActionListener(e -> { if (!loading) { fillDoctors(); rebuild(); } });
        doctorBox.addActionListener(e -> { if (!loading) rebuild(); });
        DefaultListCellRenderer names = new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                                   boolean sel, boolean focus) {
                String text = value instanceof Department d ? d.getName()
                        : value instanceof Doctor d ? d.getName() + "  (" + d.getSpecialty() + ")"
                        : String.valueOf(value);
                return super.getListCellRendererComponent(list, text, index, sel, focus);
            }
        };
        departmentBox.setRenderer(names);
        doctorBox.setRenderer(names);
        UIKit.styleComboBox(departmentBox);
        UIKit.styleComboBox(doctorBox);
        departmentBox.setPreferredSize(new Dimension(160, 36));
        doctorBox.setPreferredSize(new Dimension(230, 36));

        tools.add(prev);
        tools.add(dateSpinner);
        tools.add(next);
        tools.add(today);
        tools.add(Box.createHorizontalStrut(10));
        tools.add(dayButton);
        tools.add(weekButton);
        tools.add(Box.createHorizontalStrut(10));
        tools.add(departmentBox);
        tools.add(doctorBox);

        top.add(titles, BorderLayout.NORTH);
        top.add(tools, BorderLayout.CENTER);
        return top;
    }

    private void styleViewButtons() {
        setChosen(dayButton, !weekView);
        setChosen(weekButton, weekView);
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
        String departmentId = dep instanceof Department d ? d.getId() : null;
        for (Doctor d : service.activeDoctors(departmentId)) {
            doctorBox.addItem(d);
            if (keep instanceof Doctor k && k.getId().equals(d.getId())) restore = d;
        }
        doctorBox.setSelectedItem(restore);
        loading = false;
    }

    // ------------------------------------------------------------------ grid
    private JComponent buildGrid() {
        UIKit.styleTable(grid);
        grid.setRowHeight(46);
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
        scroll.setBorder(BorderFactory.createLineBorder(UIKit.BORDER_COLOR));
        scroll.getViewport().setBackground(UIKit.SURFACE_COLOR);
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.setBorder(new EmptyBorder(0, 0, 0, 14));
        wrap.add(scroll);
        return wrap;
    }

    private final class GridModel extends AbstractTableModel {
        private List<String> columns = List.of("Time");
        private List<LocalTime> times = List.of();
        private Cell[][] cells = new Cell[0][0];

        void set(List<String> columns, List<LocalTime> times, Cell[][] cells) {
            this.columns = columns; this.times = times; this.cells = cells;
            fireTableStructureChanged();
            if (grid.getColumnCount() > 0) grid.getColumnModel().getColumn(0).setMaxWidth(70);
        }
        @Override public int getRowCount() { return times.size(); }
        @Override public int getColumnCount() { return columns.size(); }
        @Override public String getColumnName(int c) { return columns.get(c); }
        @Override public Class<?> getColumnClass(int c) { return Object.class; }
        @Override public Object getValueAt(int r, int c) { return c == 0 ? times.get(r).format(HOUR) : cells[r][c - 1]; }
    }

    private static final class CellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focus, int row, int column) {
            super.getTableCellRendererComponent(table, "", false, false, row, column);
            setHorizontalAlignment(CENTER);
            setFont(new Font(UIKit.BODY_FONT.getName(), Font.PLAIN, 12));
            setBorder(BorderFactory.createMatteBorder(1, 1, 0, 0, UIKit.BORDER_COLOR));
            if (!(value instanceof Cell cell)) {                    // time column
                setText(String.valueOf(value));
                setHorizontalAlignment(RIGHT);
                setForeground(UIKit.SECONDARY_TEXT);
                setBackground(UIKit.BACKGROUND_COLOR);
                setBorder(new EmptyBorder(0, 0, 0, 10));
                return this;
            }
            Color background;
            Color foreground = UIKit.TEXT_COLOR;
            switch (cell.kind) {
                case FREE -> { background = new Color(0xE7F7EF); foreground = new Color(0x047857); setText("Free"); }
                case BUSY -> { background = statusColor(cell.appointment.getStatus()); setText(cell.text); }
                case PAST -> { background = new Color(0xF1F5F9); foreground = new Color(0x94A3B8); setText("past"); }
                case GAP -> background = new Color(0xF8FAFC);
                default -> background = new Color(0xE5E7EB);
            }
            setBackground(background);
            setForeground(foreground);
            if (selected && (cell.kind == Kind.FREE || cell.kind == Kind.BUSY)) {
                setBorder(BorderFactory.createLineBorder(UIKit.ACCENT_COLOR, 3));
            }
            return this;
        }
    }

    private static Color statusColor(AppointmentStatus s) {
        return switch (s) {
            case BOOKED -> new Color(0xBFDBFE);
            case CHECKED_IN -> new Color(0xFDE68A);
            case IN_PROGRESS -> new Color(0xDDD6FE);
            case COMPLETED -> new Color(0xBBF7D0);
            default -> new Color(0xE5E7EB);
        };
    }

    private JComponent buildLegend() {
        JPanel legend = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        legend.setOpaque(false);
        legend.add(swatch("Free", new Color(0xE7F7EF)));
        for (AppointmentStatus s : new AppointmentStatus[]{AppointmentStatus.BOOKED, AppointmentStatus.CHECKED_IN,
                AppointmentStatus.IN_PROGRESS, AppointmentStatus.COMPLETED}) {
            legend.add(swatch(s.name().replace('_', ' ').toLowerCase(), statusColor(s)));
        }
        legend.add(swatch("not working", new Color(0xE5E7EB)));
        return legend;
    }

    private JComponent swatch(String text, Color color) {
        JLabel l = styledLabel("  " + text, 12, false, UIKit.SECONDARY_TEXT);
        l.setIcon(new Icon() {
            public void paintIcon(Component c, Graphics g, int x, int y) {
                g.setColor(color); g.fillRoundRect(x, y, 16, 16, 4, 4);
                g.setColor(UIKit.BORDER_COLOR); g.drawRoundRect(x, y, 16, 16, 4, 4);
            }
            public int getIconWidth() { return 16; }
            public int getIconHeight() { return 16; }
        });
        return l;
    }

    /** Builds the squares for the chosen date, view, department and doctor. */
    private void rebuild() {
        if (loading) return;
        LocalDate date = selectedDate();
        boolean week = weekView;

        List<Doctor> shown = new ArrayList<>();
        Object pick = doctorBox.getSelectedItem();
        if (pick instanceof Doctor d) {
            shown.add(d);
        } else if (week) {
            if (doctorBox.getItemCount() > 1) shown.add((Doctor) doctorBox.getItemAt(1));   // week needs one doctor
        } else {
            for (int i = 1; i < doctorBox.getItemCount(); i++) shown.add((Doctor) doctorBox.getItemAt(i));
        }

        if (shown.isEmpty()) {
            gridModel.set(List.of("Time"), List.of(), new Cell[0][0]);
            summary.setText("No active doctors to show");
            updateSide();
            return;
        }

        // row height = largest step that fits every doctor's slots and hours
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
        summary.setText(range + "   |   " + booked + " booked   |   " + free + " free slots");
        updateSide();
    }

    private Cell makeCell(Doctor d, LocalDateTime t, List<Appointment> list, int step) {
        LocalTime time = t.toLocalTime();
        boolean works = d.isActive() && d.getWorkingDays().contains(t.getDayOfWeek())
                && !time.isBefore(d.getStartTime()) && time.isBefore(d.getEndTime());
        if (!works) return new Cell(Kind.OFF, t, d, null, "");
        for (Appointment a : list) {
            if (!a.getStartTime().isAfter(t) && t.isBefore(a.getEndTime())) {
                boolean firstRow = !a.getStartTime().isBefore(t) && a.getStartTime().isBefore(t.plusMinutes(step));
                Patient p = patients.findById(a.getPatientId());
                String label = firstRow
                        ? "<html><center><b>" + (p == null ? a.getPatientId() : p.getName()) + "</b><br>"
                                + a.getStatus().name().replace('_', ' ').toLowerCase() + "</center></html>"
                        : "";
                return new Cell(Kind.BUSY, t, d, a, label);
            }
        }
        boolean slotStart = java.time.Duration.between(d.getStartTime(), time).toMinutes() % d.getSlotMinutes() == 0
                && d.worksAt(t);
        if (!slotStart) return new Cell(Kind.GAP, t, d, null, "");
        if (!t.isAfter(LocalDateTime.now())) return new Cell(Kind.PAST, t, d, null, "");
        return new Cell(Kind.FREE, t, d, null, "");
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

    // ------------------------------------------------------------------ side card
    private void updateSide() {
        side.removeAll();
        side.setLayout(new BorderLayout(0, 12));
        Cell c = selectedCell();
        boolean free = c != null && c.kind == Kind.FREE;
        Appointment a = c == null ? null : c.appointment;

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.add(styledLabel("Selected slot", 12, true, UIKit.SECONDARY_TEXT));
        info.add(Box.createVerticalStrut(8));
        if (c == null || (c.kind != Kind.FREE && c.kind != Kind.BUSY)) {
            info.add(styledLabel("<html>Click a green square to book,<br>or a coloured one to manage<br>an appointment.</html>",
                    13, false, UIKit.SECONDARY_TEXT));
        } else {
            info.add(styledLabel(c.doctor.getName(), 17, true, UIKit.TEXT_COLOR));
            info.add(styledLabel(c.doctor.getSpecialty(), 12, false, UIKit.SECONDARY_TEXT));
            info.add(Box.createVerticalStrut(10));
            LocalDateTime when = a == null ? c.time : a.getStartTime();
            info.add(styledLabel(when.format(NICE) + "  " + when.format(HOUR), 14, true, UIKit.ACCENT_COLOR));
            info.add(Box.createVerticalStrut(10));
            if (free) {
                info.add(styledLabel(c.doctor.getSlotMinutes() + " minute slot - available", 13, false, UIKit.TEXT_COLOR));
            } else {
                Patient p = patients.findById(a.getPatientId());
                info.add(styledLabel(p == null ? a.getPatientId() : p.getName(), 15, true, UIKit.TEXT_COLOR));
                info.add(styledLabel(a.getPatientId() + (p == null ? "" : "  |  " + p.getPhone()), 12, false, UIKit.SECONDARY_TEXT));
                info.add(Box.createVerticalStrut(8));
                JLabel badge = styledLabel("  " + a.getStatus().name().replace('_', ' ') + "  ", 12, true, UIKit.TEXT_COLOR);
                badge.setOpaque(true);
                badge.setBackground(statusColor(a.getStatus()));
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
        for (JButton b : new JButton[]{bookButton, rescheduleButton, cancelButton, noShowButton}) {
            b.setOpaque(true);
            if (!b.isEnabled()) {
                b.setForeground(UIKit.SECONDARY_TEXT);
                b.setBackground(UIKit.BACKGROUND_COLOR);
            } else if (b == bookButton) {
                b.setForeground(UIKit.TEXT_COLOR);
                b.setBackground(UIKit.PRIMARY_COLOR);
            } else if (b == cancelButton) {
                b.setForeground(UIKit.TEXT_COLOR);
                b.setBackground(UIKit.ERROR_COLOR);
            } else {
                b.setForeground(UIKit.TEXT_COLOR);
                b.setBackground(UIKit.SURFACE_COLOR);
            }
            buttons.add(b);
        }
        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.setOpaque(false);
        south.add(statusLine, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.CENTER);
        side.add(south, BorderLayout.SOUTH);
        side.revalidate();
        side.repaint();
    }

    // ------------------------------------------------------------------ actions
    /** Runs a service call; shows its refusal message, or a short success line. */
    private void run(Supplier<String> action, String success) {
        try {
            String refused = action.get();
            if (refused != null) {
                UIKit.showError(this, refused);
                statusLine.setText(" ");
            } else {
                statusLine.setText(success);   // the grid itself refreshes through onDataChanged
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
        UIKit.styleTextField(search);
        DefaultListModel<Patient> found = new DefaultListModel<>();
        JList<Patient> list = new JList<>(found);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setFixedCellHeight(34);
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                Patient p = (Patient) v;
                return super.getListCellRendererComponent(l, "  " + p.getId() + "   " + p.getName() + "   " + p.getPhone(), i, s, f);
            }
        });
        Runnable fill = () -> {
            found.clear();
            for (Patient p : patients.search(search.getText())) if (p.isActive()) found.addElement(p);
        };
        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { fill.run(); }
            public void removeUpdate(DocumentEvent e) { fill.run(); }
            public void changedUpdate(DocumentEvent e) { fill.run(); }
        });
        fill.run();

        JLabel error = styledLabel(" ", 12, true, UIKit.ERROR_COLOR);
        JButton confirm = styledButton("Book", true);
        JButton cancel = styledButton("Cancel", false);
        cancel.addActionListener(e -> dialog.dispose());
        confirm.addActionListener(e -> {
            Patient p = list.getSelectedValue();
            String problem = Validator.required(p == null ? null : p.getId(), "Patient");
            if (problem != null) { error.setText("Select a patient from the list."); return; }
            try {
                service.book(p.getId(), cell.doctor.getId(), cell.time);
                statusLine.setText("Booked " + p.getName() + " at " + cell.time.format(HOUR) + ".");
                dialog.dispose();
            } catch (HospitalException ex) {
                error.setText(ex.getMessage());
            }
            catch (IllegalArgumentException ex) {
                error.setText(ex.getMessage());
            }
        });

        JPanel head = new JPanel(new GridLayout(2, 1));
        head.setOpaque(false);
        head.add(styledLabel(cell.doctor.getName() + "  -  " + cell.doctor.getSpecialty(), 16, true, UIKit.TEXT_COLOR));
        head.add(styledLabel(cell.time.format(NICE) + " at " + cell.time.format(HOUR), 14, true, UIKit.ACCENT_COLOR));

        JPanel body = new JPanel(new BorderLayout(0, 8));
        UIKit.stylePanel(body);
        body.setBorder(new EmptyBorder(16, 22, 8, 22));
        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);
        top.add(head, BorderLayout.NORTH);
        top.add(search, BorderLayout.SOUTH);
        search.setToolTipText("Search active patients by ID, name or phone");
        body.add(top, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(list);
        list.setForeground(UIKit.TEXT_COLOR);
        list.setBackground(UIKit.SURFACE_COLOR);
        scroll.getViewport().setBackground(UIKit.SURFACE_COLOR);
        scroll.setPreferredSize(new Dimension(420, 200));
        body.add(scroll, BorderLayout.CENTER);

        JPanel foot = new JPanel(new BorderLayout(0, 8));
        foot.setBackground(UIKit.BACKGROUND_COLOR);
        foot.setBorder(new EmptyBorder(0, 22, 16, 22));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(cancel);
        buttons.add(confirm);
        foot.add(error, BorderLayout.NORTH);
        foot.add(buttons, BorderLayout.SOUTH);

        dialog.add(body, BorderLayout.CENTER);
        dialog.add(foot, BorderLayout.SOUTH);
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
        slots.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                return super.getListCellRendererComponent(l, v == null ? "" : ((LocalDateTime) v).format(HOUR), i, s, f);
            }
        });
        Runnable fill = () -> {
            slots.removeAllItems();
            for (LocalDateTime t : service.freeSlots(a.getDoctorId(), toLocal(day.getValue()))) slots.addItem(t);
        };
        day.addChangeListener(e -> fill.run());
        fill.run();

        JLabel error = styledLabel(" ", 12, true, UIKit.ERROR_COLOR);
        JButton confirm = styledButton("Move appointment", true);
        JButton cancel = styledButton("Cancel", false);
        cancel.addActionListener(e -> dialog.dispose());
        confirm.addActionListener(e -> {
            LocalDateTime chosen = (LocalDateTime) slots.getSelectedItem();
            String problem = Validator.firstError(
                    Validator.required(chosen == null ? null : chosen.toString(), "New time"),
                    chosen == null ? null : Validator.future(chosen, "New time"));
            if (problem != null) { error.setText(problem.equals("New time is required.")
                    ? "No free slot chosen. Try another day." : problem); return; }
            try {
                service.reschedule(a.getId(), chosen);
                statusLine.setText("Moved to " + chosen.format(NICE) + " " + chosen.format(HOUR) + ".");
                dialog.dispose();
            } catch (HospitalException ex) {
                error.setText(ex.getMessage());
            }
            catch (IllegalStateException ex) {
                error.setText(ex.getMessage());
            }
        });

        JPanel body = new JPanel(new GridLayout(0, 1, 0, 6));
        UIKit.stylePanel(body);
        body.setBorder(new EmptyBorder(16, 22, 8, 22));
        body.add(styledLabel("Move " + (patients.findById(a.getPatientId()) == null ? a.getPatientId()
                : patients.findById(a.getPatientId()).getName()), 16, true, UIKit.TEXT_COLOR));
        body.add(styledLabel("Now: " + a.getStartTime().format(NICE) + " at " + a.getStartTime().format(HOUR)
                + "  (" + (doctor == null ? "" : doctor.getName()) + ")", 12, false, UIKit.SECONDARY_TEXT));
        body.add(styledLabel("New date", 12, true, UIKit.SECONDARY_TEXT));
        body.add(day);
        body.add(styledLabel("New time (free slots only)", 12, true, UIKit.SECONDARY_TEXT));
        body.add(slots);

        JPanel foot = new JPanel(new BorderLayout(0, 8));
        foot.setBackground(UIKit.BACKGROUND_COLOR);
        foot.setBorder(new EmptyBorder(0, 22, 16, 22));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(cancel);
        buttons.add(confirm);
        foot.add(error, BorderLayout.NORTH);
        foot.add(buttons, BorderLayout.SOUTH);

        dialog.add(body, BorderLayout.CENTER);
        dialog.add(foot, BorderLayout.SOUTH);
        dialog.getRootPane().setDefaultButton(confirm);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(380, 0));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    // ------------------------------------------------------------------ date helpers
    private static JSpinner dateSpinner(LocalDate initial) {
        JSpinner s = new JSpinner(new SpinnerDateModel(toDate(initial), null, null, java.util.Calendar.DAY_OF_MONTH));
        s.setEditor(new JSpinner.DateEditor(s, "EEE dd MMM yyyy"));
        s.setFont(new Font(UIKit.BODY_FONT.getName(), Font.BOLD, 13));
        return s;
    }

    private static JLabel styledLabel(String text, int size, boolean bold, Color color) {
        JLabel label = new JLabel(text);
        if (size >= 24) {
            UIKit.styleTitle(label);
        } else if (size >= 18) {
            UIKit.styleHeading(label);
        } else if (UIKit.SECONDARY_TEXT.equals(color)) {
            UIKit.styleSecondaryLabel(label);
        } else {
            UIKit.styleLabel(label);
        }
        label.setFont(new Font(UIKit.BODY_FONT.getName(), bold ? Font.BOLD : Font.PLAIN, size));
        label.setForeground(color);
        return label;
    }

    private static JButton styledButton(String text, boolean primary) {
        JButton button = new JButton(text);
        if (primary) {
            UIKit.stylePrimaryButton(button);
        } else {
            UIKit.styleSecondaryButton(button);
        }
        return button;
    }

    private static JPanel styledCard() {
        JPanel card = new JPanel();
        UIKit.styleCard(card);
        return card;
    }

    private static void setChosen(JButton button, boolean chosen) {
        button.setBackground(chosen ? UIKit.PRIMARY_COLOR : UIKit.SURFACE_COLOR);
        button.setForeground(UIKit.TEXT_COLOR);
    }

    private LocalDate selectedDate() { return toLocal(dateSpinner.getValue()); }

    private static LocalDate toLocal(Object date) {
        return ((Date) date).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private static Date toDate(LocalDate d) {
        return Date.from(d.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant());
    }
}
