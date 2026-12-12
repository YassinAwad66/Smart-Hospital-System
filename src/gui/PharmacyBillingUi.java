package gui;

import exceptions.HospitalException;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import javax.swing.plaf.basic.BasicSplitPaneDivider;
import javax.swing.plaf.basic.BasicSplitPaneUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.regex.Pattern;

/** Swing layout and input helpers for the pharmacy and billing screens. */
final class PharmacyBillingUi {
    static final Color CANVAS = UIKit.BACKGROUND_COLOR;
    static final Color SURFACE = UIKit.SURFACE_COLOR;
    static final Color INK = UIKit.TEXT_COLOR;
    static final Color MUTED = UIKit.SECONDARY_TEXT;
    static final Color LINE = UIKit.BORDER_COLOR;
    static final Color PRIMARY = UIKit.ACCENT_COLOR;
    static final Color TINT = UIKit.PRIMARY_HOVER;
    static final Color NAVY = UIKit.BACKGROUND_COLOR;
    static final Color NAV_SELECTED = UIKit.PRIMARY_HOVER;
    static final Color NAV_HOVER = UIKit.SURFACE_COLOR;
    static final Color LIGHT_INK = UIKit.TEXT_COLOR;
    static final Color LIGHT_MUTED = UIKit.SECONDARY_TEXT;
    static final Color LIGHT_ACCENT = UIKit.ACCENT_COLOR;
    static final Color SUCCESS = UIKit.SUCCESS_COLOR;
    static final Color WARNING = UIKit.WARNING_COLOR;
    static final Color DANGER = UIKit.ERROR_COLOR;

    enum Glyph { CROSS, CAPSULE, BOX, ALERT, INVOICE, WALLET }

    private PharmacyBillingUi() {}

    static Font font(int size, boolean bold) {
        return UIKit.BODY_FONT.deriveFont(bold ? Font.BOLD : Font.PLAIN, (float) size);
    }



    static JPanel stack() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        return panel;
    }

    static JLabel label(String text, int size, boolean bold, Color color) {
        JLabel label = new JLabel(text);
        label.setForeground(color);
        label.setFont(font(size, bold));
        return label;
    }

    static JPanel header(String title, String subtitle) {
        return header(title, subtitle, null);
    }

    static JPanel header(String title, String subtitle, JComponent action) {
        JPanel pageTitle = new JPanel(new BorderLayout(20, 0));
        pageTitle.setOpaque(false);
        pageTitle.setBorder(new EmptyBorder(1, 1, 2, 1));
        JPanel header = stack();
        JLabel heading = new JLabel(title);
        UIKit.styleTitle(heading);
        header.add(heading);
        header.add(Box.createVerticalStrut(4));
        JLabel description = new JLabel(subtitle);
        UIKit.styleSecondaryLabel(description);
        header.add(description);
        pageTitle.add(header, BorderLayout.CENTER);
        if (action != null) {
            JPanel right = new JPanel(new GridBagLayout());
            right.setOpaque(false);
            right.add(action);
            pageTitle.add(right, BorderLayout.LINE_END);
        }
        return pageTitle;
    }

    static void page(JPanel page) {
        page.setLayout(new BorderLayout(0, 17));
        UIKit.stylePanel(page);
        page.setBorder(new EmptyBorder(20, 22, 16, 22));
    }

    static JPanel card(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        UIKit.styleCard(panel);
        return panel;
    }

    static JPanel metric(String name, JLabel value, Glyph glyph, boolean attention) {
        JPanel card = new JPanel(new BorderLayout(11, 0));
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(3, 6, 3, 9));
        JPanel text = stack();
        text.add(label(name, 12, false, MUTED));
        text.add(Box.createVerticalStrut(3));
        text.add(value);
        card.add(text, BorderLayout.CENTER);
        JPanel icon = new JPanel(new GridBagLayout());
        icon.setOpaque(false);
        icon.add(iconBadge(glyph, attention ? WARNING : PRIMARY,
                CANVAS, 38));
        card.add(icon, BorderLayout.LINE_START);
        return card;
    }

    static JPanel overview(JPanel... metrics) {
        JPanel strip = card(new GridLayout(1, metrics.length));
        strip.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE), new EmptyBorder(10, 12, 10, 12)));
        for (int i = 0; i < metrics.length; i++) {
            JPanel cell = new JPanel(new BorderLayout());
            cell.setOpaque(false);
            if (i > 0) cell.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, LINE));
            cell.add(metrics[i]);
            strip.add(cell);
        }
        return strip;
    }

    static JPanel split(JPanel list, JPanel detail, int listWidth) {
        JPanel shell = card(new BorderLayout());
        shell.setBorder(BorderFactory.createLineBorder(LINE));
        list.setPreferredSize(new Dimension(listWidth, 0));
        list.setMinimumSize(new Dimension(245, 0));
        detail.setMinimumSize(new Dimension(360, 0));
        list.setBorder(new EmptyBorder(16, 15, 15, 12));
        detail.setBorder(new EmptyBorder(15, 17, 15, 17));
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, list, detail) {
            @Override protected void paintChildren(Graphics graphics) {
                super.paintChildren(graphics);
                if (!(getUI() instanceof BasicSplitPaneUI ui)) return;
                BasicSplitPaneDivider divider = ui.getDivider();
                Rectangle bounds = divider.getBounds();
                Graphics2D paint = (Graphics2D) graphics.create();
                smooth(paint);
                int x = bounds.x + bounds.width / 2;
                int middle = bounds.y + bounds.height / 2;
                paint.setColor(LINE);
                paint.drawLine(x, 8, x, getHeight() - 8);
                paint.setColor(divider.isMouseOver() ? TINT : CANVAS);
                paint.fillRoundRect(x - 4, middle - 16, 9, 32, 8, 8);
                paint.setColor(MUTED);
                for (int y = -7; y <= 7; y += 7) paint.fillOval(x - 1, middle + y - 1, 3, 3);
                paint.dispose();
            }
        };
        split.setContinuousLayout(true);
        split.setOpaque(false);
        split.setUI(new BasicSplitPaneUI() {
            @Override public BasicSplitPaneDivider createDefaultDivider() {
                return new BasicSplitPaneDivider(this) {
                    @Override public void paint(Graphics graphics) {}
                };
            }
        });
        split.setBorder(null);
        split.setDividerSize(12);
        split.setResizeWeight(0.34);
        split.setDividerLocation(listWidth);
        split.getAccessibleContext().setAccessibleName("Resize list and details");
        shell.add(split, BorderLayout.CENTER);
        return shell;
    }

    static JPanel flat(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    static JPanel activityBand(JLabel headline, JLabel caption, JProgressBar progress) {
        JPanel panel = new JPanel(new BorderLayout(0, 9)) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D paint = (Graphics2D) graphics.create();
                smooth(paint);
                paint.setColor(CANVAS);
                paint.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                paint.dispose();
            }
        };
        panel.setBorder(new EmptyBorder(11, 13, 11, 13));
        panel.setOpaque(false);
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 75));
        JPanel top = flat(new BorderLayout(12, 0));
        top.add(headline, BorderLayout.CENTER);
        top.add(caption, BorderLayout.LINE_END);
        panel.add(top, BorderLayout.NORTH);
        panel.add(progress, BorderLayout.SOUTH);
        return panel;
    }

    static JProgressBar progress() {
        JProgressBar progress = new JProgressBar(0, 100) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D paint = (Graphics2D) graphics.create();
                smooth(paint);
                paint.setColor(new Color(255, 255, 255, 36));
                paint.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                int filled = (int) Math.round(getWidth() * getPercentComplete());
                if (filled > 0) {
                    paint.setColor(LIGHT_ACCENT);
                    paint.fillRoundRect(0, 0, filled, getHeight(), 8, 8);
                }
                paint.dispose();
            }
        };
        progress.setOpaque(false);
        progress.setBorderPainted(false);
        progress.setPreferredSize(new Dimension(0, 5));
        return progress;
    }

    static JComponent iconBadge(Glyph glyph, Color ink, Color background, int size) {
        return new JComponent() {
            @Override public Dimension getPreferredSize() { return new Dimension(size, size); }

            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D paint = (Graphics2D) graphics.create();
                smooth(paint);
                paint.setColor(background);
                paint.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                paint.translate((getWidth() - 20) / 2.0, (getHeight() - 20) / 2.0);
                paint.setColor(ink);
                paint.setStroke(new BasicStroke(1.65f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                switch (glyph) {
                    case CROSS -> {
                        paint.drawLine(10, 4, 10, 16);
                        paint.drawLine(4, 10, 16, 10);
                    }
                    case CAPSULE -> {
                        paint.rotate(-Math.PI / 4, 10, 10);
                        paint.drawRoundRect(2, 6, 16, 8, 8, 8);
                        paint.drawLine(10, 6, 10, 14);
                    }
                    case BOX, WALLET -> {
                        paint.drawRoundRect(3, 5, 14, 12, 3, 3);
                        paint.drawLine(3, 9, 17, 9);
                        paint.drawLine(6, 13, 10, 13);
                    }
                    case ALERT -> {
                        paint.drawPolygon(new int[]{10, 18, 2}, new int[]{2, 17, 17}, 3);
                        paint.drawLine(10, 7, 10, 11);
                        paint.drawLine(10, 14, 10, 14);
                    }
                    case INVOICE -> {
                        paint.drawRoundRect(4, 2, 12, 16, 3, 3);
                        paint.drawLine(7, 7, 13, 7);
                        paint.drawLine(7, 10, 13, 10);
                        paint.drawLine(7, 13, 11, 13);
                    }
                }
                paint.dispose();
            }
        };
    }

    private static void smooth(Graphics2D paint) {
        paint.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    }

    static JPanel facts() {
        JPanel band = new JPanel(new GridLayout(1, 0, 12, 0));
        band.setBackground(CANVAS);
        band.setBorder(new EmptyBorder(10, 12, 10, 12));
        band.setAlignmentX(Component.LEFT_ALIGNMENT);
        band.setMaximumSize(new Dimension(Integer.MAX_VALUE, 67));
        return band;
    }

    static JPanel fact(String name, JLabel value) {
        JPanel panel = stack();
        panel.add(label(name, 11, false, MUTED));
        panel.add(Box.createVerticalStrut(4));
        panel.add(value);
        return panel;
    }

    static JButton button(String text, boolean primary) {
        JButton button = new JButton(text);
        if (primary) UIKit.stylePrimaryButton(button);
        else UIKit.styleSecondaryButton(button);
        return button;
    }

    static JTextField field(int columns) {
        JTextField field = new JTextField(columns);
        UIKit.styleTextField(field);
        return field;
    }

    static void message(Component owner, String title, JComponent body) {
        showDialog(owner, title, body, false);
    }


    static void watch(JTextField field, Runnable action) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { action.run(); }
            @Override public void removeUpdate(DocumentEvent event) { action.run(); }
            @Override public void changedUpdate(DocumentEvent event) { action.run(); }
        });
    }

    static JTable table(String empty, String... columns) {
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
            @Override public Class<?> getColumnClass(int column) {
                Object value = getRowCount() == 0 ? null : getValueAt(0, column);
                return value == null ? Object.class : value.getClass();
            }
        };
        JTable table = new JTable(model) {
            @Override protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                if (getRowCount() == 0) {
                    graphics.setFont(font(13, false));
                    graphics.setColor(MUTED);
                    int x = Math.max(8, (getWidth() - graphics.getFontMetrics().stringWidth(empty)) / 2);
                    graphics.drawString(empty, x, Math.max(25, getHeight() / 2));
                }
            }
        };
        UIKit.styleTable(table);
        table.setShowVerticalLines(false);
        table.setGridColor(LINE);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setFont(font(12, true));
        table.getTableHeader().setBackground(CANVAS);
        table.getTableHeader().setForeground(MUTED);
        table.getTableHeader().setReorderingAllowed(false);
        
        table.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable source, Object value,
                        boolean selected, boolean focus, int row, int column) {
                super.getTableCellRendererComponent(source, value, selected, focus, row, column);
                setFont(font(11, true));
                setForeground(MUTED);
                setBackground(CANVAS);
                setBorder(new EmptyBorder(0, 9, 0, 8));
                setHorizontalAlignment(SwingConstants.LEFT);
                return this;
            }
        });
        DefaultTableCellRenderer cell = new DefaultTableCellRenderer() {
            private Color pillInk;
            private Color pillBackground;

            @Override public Component getTableCellRendererComponent(JTable source, Object value,
                        boolean selected, boolean focus, int row, int column) {
                super.getTableCellRendererComponent(source, value, selected, focus, row, column);
                setBorder(focus ? BorderFactory.createMatteBorder(0, 2, 0, 0, PRIMARY)
                        : new EmptyBorder(0, 8, 0, 8));
                setBackground(selected ? UIKit.PRIMARY_HOVER : SURFACE);
                setHorizontalAlignment(value instanceof Number ? SwingConstants.RIGHT : SwingConstants.LEFT);
                if (value instanceof BigDecimal amount) setText(amount.toPlainString());
                String status = "Status".equals(source.getColumnName(column))
                        ? String.valueOf(value).toLowerCase(Locale.ROOT) : "";
                pillInk = null;
                pillBackground = null;
                switch (status) {
                    case "paid", "in stock" -> {
                        pillInk = SUCCESS;
                        pillBackground = CANVAS;
                    }
                    case "low stock", "partial", "partially paid", "pending" -> {
                        pillInk = WARNING;
                        pillBackground = CANVAS;
                    }
                    case "out of stock", "unpaid", "cancelled" -> {
                        pillInk = DANGER;
                        pillBackground = CANVAS;
                    }
                }
                setForeground(INK);
                return this;
            }

            @Override protected void paintComponent(Graphics graphics) {
                if (pillInk == null || getText() == null || getWidth() < 28) {
                    super.paintComponent(graphics);
                    return;
                }
                Graphics2D paint = (Graphics2D) graphics.create();
                smooth(paint);
                paint.setColor(getBackground());
                paint.fillRect(0, 0, getWidth(), getHeight());
                paint.setFont(font(11, true));
                FontMetrics metrics = paint.getFontMetrics();
                int width = Math.min(getWidth() - 12, metrics.stringWidth(getText()) + 16);
                int y = (getHeight() - 22) / 2;
                paint.setColor(pillBackground);
                paint.fillRoundRect(7, y, width, 22, 22, 22);
                paint.setColor(pillInk);
                paint.clipRect(7, y, width, 22);
                paint.drawString(getText(), 14, y + (22 - metrics.getHeight()) / 2 + metrics.getAscent());
                paint.dispose();
            }
        };
        for (int index = 0; index < columns.length; index++) {
            table.getColumnModel().getColumn(index).setCellRenderer(cell);
        }
        table.setAutoCreateRowSorter(true);
        return table;
    }

    static JScrollPane scroll(JTable table, int preferredHeight) {
        JScrollPane scroll = new JScrollPane(table);
        scroll.setColumnHeaderView(table.getTableHeader());
        scroll.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, LINE));
        scroll.getViewport().setBackground(SURFACE);
        scroll.setPreferredSize(new Dimension(0, preferredHeight));
        return scroll;
    }

    static JTabbedPane tabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(font(13, true));
        tabs.setForeground(INK);
        tabs.setOpaque(false);
        tabs.setUI(new BasicTabbedPaneUI() {
            @Override protected void installDefaults() {
                super.installDefaults();
                tabInsets = new Insets(8, 14, 10, 14);
                selectedTabPadInsets = new Insets(0, 0, 0, 0);
                tabAreaInsets = new Insets(0, 0, 4, 0);
                contentBorderInsets = new Insets(0, 0, 0, 0);
            }

            @Override protected void paintTabBackground(Graphics graphics, int placement, int index,
                        int x, int y, int width, int height, boolean selected) {
                if (selected) {
                    graphics.setColor(TINT);
                    graphics.fillRoundRect(x + 1, y, width - 3, height - 3, 8, 8);
                }
            }

            @Override protected void paintTabBorder(Graphics graphics, int placement, int index,
                        int x, int y, int width, int height, boolean selected) {
                if (selected) {
                    graphics.setColor(PRIMARY);
                    graphics.fillRect(x + 7, y + height - 3, width - 14, 2);
                }
            }

            @Override protected void paintContentBorder(Graphics graphics, int placement, int selectedIndex) {}
        });
        return tabs;
    }

    static void widths(JTable table, int... widths) {
        for (int i = 0; i < widths.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
    }

    static void rows(JTable table, Object[][] rows) {
        DefaultTableModel model = (DefaultTableModel) table.getModel();
        model.setRowCount(0);
        for (Object[] row : rows) model.addRow(row);
    }

    static void filter(JTable table, String query, int... columns) {
        @SuppressWarnings("unchecked")
        TableRowSorter<DefaultTableModel> sorter = (TableRowSorter<DefaultTableModel>) table.getRowSorter();
        String text = query.strip();
        sorter.setRowFilter(text.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(text), columns));
    }

    static String selectedId(JTable table) {
        int view = table.getSelectedRow();
        return view < 0 ? null : String.valueOf(table.getValueAt(view, 0));
    }

    static void select(JTable table, String id) {
        if (table.getRowCount() == 0) return;
        for (int row = 0; row < table.getRowCount(); row++) {
            if (String.valueOf(table.getValueAt(row, 0)).equals(id)) {
                table.setRowSelectionInterval(row, row);
                return;
            }
        }
        table.setRowSelectionInterval(0, 0);
    }

    static JPanel form(Object... fields) {
        JPanel panel = flat(new GridLayout(0, 2, 12, 9));
        for (int i = 0; i < fields.length; i += 2) {
            JLabel label = label((String) fields[i], 13, true, INK);
            JComponent field = (JComponent) fields[i + 1];
            label.setLabelFor(field);
            panel.add(label);
            panel.add(field);
        }
        return panel;
    }

    static boolean confirm(Component owner, String title, JComponent body) {
        return showDialog(owner, title, body, true);
    }

    private static boolean showDialog(Component owner, String title, JComponent body, boolean confirmation) {
        Window window = SwingUtilities.getWindowAncestor(owner);
        JDialog dialog = new JDialog(window, title, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        JPanel content = new JPanel(new BorderLayout(0, 16));
        UIKit.styleCard(content);
        content.add(label(title, UIKit.HEADING_FONT.getSize(), true, INK), BorderLayout.NORTH);
        content.add(body, BorderLayout.CENTER);

        JPanel actions = flat(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        JButton close = button(confirmation ? "Confirm" : "Close", true);
        if (confirmation) {
            JButton cancel = button("Cancel", false);
            cancel.addActionListener(event -> dialog.dispose());
            actions.add(cancel);
        }
        boolean[] accepted = {false};
        close.addActionListener(event -> {
            accepted[0] = true;
            dialog.dispose();
        });
        actions.add(close);
        content.add(actions, BorderLayout.SOUTH);
        dialog.setContentPane(content);
        dialog.getRootPane().setDefaultButton(close);
        dialog.getRootPane().registerKeyboardAction(event -> dialog.dispose(),
                KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
        return accepted[0];
    }

    static void runAction(Component owner, Runnable operation) {
        try {
            operation.run();
        } catch (HospitalException | IllegalArgumentException | java.time.DateTimeException failure) {
            String message = failure.getMessage() == null ? "The operation could not be completed." : failure.getMessage();
            UIKit.showError(owner, message.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"));
        }
    }

    static int integer(JTextField field, String name) {
        try {
            return Integer.parseInt(field.getText().strip());
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException(name + " must be a whole number.");
        }
    }

    static BigDecimal decimal(JTextField field, String name) {
        try {
            return new BigDecimal(field.getText().strip());
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException(name + " must be a valid amount.");
        }
    }
}
