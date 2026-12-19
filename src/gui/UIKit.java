package gui;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.JTableHeader;

public final class UIKit {

    private UIKit() {

    }

    public static final Color GRADIENT_START = new Color(0x14243D);
    public static final Color GRADIENT_END = new Color(0x224B78);

    public static final Color BACKGROUND_COLOR =
            new Color(0x14243D);

    public static final Color SURFACE_COLOR =
            new Color(0x1D3656);

    public static final Color PRIMARY_COLOR =
            new Color(0x2C64D8);

    public static final Color PRIMARY_HOVER =
            new Color(0x356FCF);

    public static final Color ACCENT_COLOR =
            new Color(0xA4D5FF);

    public static final Color TEXT_COLOR =
            new Color(0xF1F5F9);

    public static final Color SECONDARY_TEXT =
            new Color(0xC1CFE2);

    public static final Color BORDER_COLOR =
            new Color(0x466487);

    public static final Color SUCCESS_COLOR =
            new Color(0x4ADE80);

    public static final Color ERROR_COLOR =
            new Color(0xB91C1C);

    public static final Color WARNING_COLOR =
            new Color(0xFBBF24);

    public static final Font TITLE_FONT =
            new Font("Segoe UI", Font.BOLD, 28);

    public static final Font HEADING_FONT =
            new Font("Segoe UI", Font.BOLD, 18);

    public static final Font BODY_FONT =
            new Font("Segoe UI", Font.PLAIN, 14);

    public static final Font SMALL_FONT =
            new Font("Segoe UI", Font.PLAIN, 12);

    public static final Font BUTTON_FONT =
            new Font("Segoe UI", Font.BOLD, 14);

    public static void stylePrimaryButton(JButton button) {
        styleButton(button, PRIMARY_COLOR, PRIMARY_HOVER, Color.WHITE, PRIMARY_COLOR);
    }

    public static void styleSecondaryButton(JButton button) {
        styleButton(button, SURFACE_COLOR, new Color(0x3D5980), TEXT_COLOR, BORDER_COLOR);
    }

    public static void styleDangerButton(JButton button) {
        styleButton(button, ERROR_COLOR, new Color(0x991B1B), Color.WHITE, ERROR_COLOR);
    }

    public static void styleTextField(JTextField field) {
        field.setFont(BODY_FONT);
        field.setForeground(TEXT_COLOR);
        field.setBackground(SURFACE_COLOR);
        field.setCaretColor(ACCENT_COLOR);
        field.setSelectionColor(PRIMARY_COLOR);
        field.setSelectedTextColor(Color.WHITE);
        field.setBorder(inputBorder(BORDER_COLOR));
        if (field.getClientProperty("UIKit.focus") == null) {
            field.putClientProperty("UIKit.focus", true);
            field.addFocusListener(new FocusAdapter() {
                public void focusGained(FocusEvent e) { field.setBorder(inputBorder(PRIMARY_COLOR)); }
                public void focusLost(FocusEvent e) { field.setBorder(inputBorder(BORDER_COLOR)); }
            });
        }
    }

    public static void stylePasswordField(
            JPasswordField field) {
        styleTextField(field);
    }

    public static void styleTitle(JLabel label) {
        label.setFont(TITLE_FONT);
        label.setForeground(TEXT_COLOR);
    }

    public static void styleHeading(JLabel label) {
        label.setFont(HEADING_FONT);
        label.setForeground(TEXT_COLOR);
    }

    public static void styleLabel(JLabel label) {
        label.setFont(BODY_FONT);
        label.setForeground(TEXT_COLOR);
    }

    public static void styleSecondaryLabel(JLabel label) {
        label.setFont(SMALL_FONT);
        label.setForeground(SECONDARY_TEXT);
    }

    
    public static void stylePanel(JPanel panel) {

        panel.setBackground(BACKGROUND_COLOR);
        applyGradient(panel, GRADIENT_START, GRADIENT_END);
    }

    
    public static void styleCard(JPanel panel) {

        panel.setBackground(SURFACE_COLOR);
        applyGradient(panel, new Color(0x1D3656), new Color(0x25476E));

        panel.setBorder(
                BorderFactory.createCompoundBorder(
                        new LineBorder(BORDER_COLOR, 1, true),
                        new EmptyBorder(20, 20, 20, 20)
                )
        );
    }

    public static void styleComboBox(
            JComboBox<?> comboBox) {

        comboBox.setFont(BODY_FONT);
        comboBox.setForeground(TEXT_COLOR);
        comboBox.setBackground(SURFACE_COLOR);

        comboBox.setBorder(
                new LineBorder(BORDER_COLOR, 1, true)
        );
    }

    public static void styleTable(JTable table) {

        table.setFont(BODY_FONT);
        table.setForeground(TEXT_COLOR);
        table.setBackground(SURFACE_COLOR);

        table.setSelectionBackground(PRIMARY_COLOR);
        table.setSelectionForeground(Color.WHITE);

        table.setRowHeight(44);
        table.setGridColor(BORDER_COLOR);

        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setDefaultRenderer(Object.class, new javax.swing.table.DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focused, int row, int column) {
                super.getTableCellRendererComponent(t, value, selected, focused, row, column);
                if (!selected) { setBackground(row % 2 == 0 ? SURFACE_COLOR : new Color(0x244162)); setForeground(TEXT_COLOR); }
                setBorder(new EmptyBorder(0, 10, 0, 10));
                return this;
            }
        });
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();

        if (header == null) return;
        header.setFont(BUTTON_FONT);
        header.setForeground(TEXT_COLOR);
        header.setBackground(new Color(0x1A3152));

        header.setPreferredSize(
                new Dimension(0, 46)
        );
    }

    private static void showMessage(
            Component parent,
            String title,
            String message,
            Color accentColor) {

        Window owner =
                parent instanceof Window ? (Window) parent : parent == null ? null : SwingUtilities.getWindowAncestor(parent);

        JDialog dialog = new JDialog(
                owner,
                title,
                Dialog.ModalityType.APPLICATION_MODAL
        );

        dialog.setDefaultCloseOperation(
                JDialog.DISPOSE_ON_CLOSE
        );

        JPanel mainPanel = new JPanel(
                new BorderLayout(15, 15)
        );

        mainPanel.setBackground(SURFACE_COLOR);
        applyGradient(mainPanel, GRADIENT_START, GRADIENT_END);
        mainPanel.setBorder(
                new EmptyBorder(22, 22, 22, 22)
        );

        JPanel content = new JPanel(
                new BorderLayout(0, 10)
        );

        content.setOpaque(false);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(HEADING_FONT);
        titleLabel.setForeground(accentColor);

        JLabel messageLabel = new JLabel(
                "<html><div style='width:300px;'>"
                + escapeHtml(message) +
                "</div></html>"
        );

        messageLabel.setFont(BODY_FONT);
        messageLabel.setForeground(TEXT_COLOR);

        content.add(titleLabel, BorderLayout.NORTH);
        content.add(messageLabel, BorderLayout.CENTER);

        JButton okButton = new JButton("OK");
        stylePrimaryButton(okButton);

        okButton.addActionListener(
                e -> dialog.dispose()
        );

        JPanel footer = new JPanel(
                new FlowLayout(FlowLayout.RIGHT)
        );

        footer.setOpaque(false);
        footer.add(okButton);

        mainPanel.add(content, BorderLayout.CENTER);
        mainPanel.add(footer, BorderLayout.SOUTH);

        JPanel accentBar = new JPanel();
        accentBar.setBackground(accentColor);
        accentBar.setPreferredSize(
                new Dimension(0, 5)
        );

        dialog.add(accentBar, BorderLayout.NORTH);
        dialog.add(mainPanel, BorderLayout.CENTER);

        dialog.getRootPane().setDefaultButton(okButton);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(400, 210));
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }

    public static void showSuccess(
            Component parent, String message) {

        showMessage(
                parent,
                "Success",
                message,
                SUCCESS_COLOR
        );
    }

    public static void showError(
            Component parent, String message) {

        showMessage(
                parent,
                "Error",
                message,
                ERROR_COLOR
        );
    }

    public static void showWarning(
            Component parent, String message) {

        showMessage(
                parent,
                "Warning",
                message,
                WARNING_COLOR
        );
    }

    public static void showInfo(
            Component parent, String message) {

        showMessage(
                parent,
                "Information",
                message,
                ACCENT_COLOR
        );
    }

    public static boolean showConfirm(
            Component parent,
            String message) {

        Window owner =
                parent instanceof Window ? (Window) parent : parent == null ? null : SwingUtilities.getWindowAncestor(parent);

        JDialog dialog = new JDialog(
                owner,
                "Confirmation",
                Dialog.ModalityType.APPLICATION_MODAL
        );

        final boolean[] confirmed = {false};

        JPanel panel = new JPanel(
                new BorderLayout(15, 20)
        );

        panel.setBackground(SURFACE_COLOR);
        applyGradient(panel, GRADIENT_START, GRADIENT_END);
        panel.setBorder(
                new EmptyBorder(25, 25, 25, 25)
        );

        JLabel label = new JLabel(
                "<html><div style='width:300px;'>"
                + escapeHtml(message) +
                "</div></html>"
        );

        label.setFont(BODY_FONT);
        label.setForeground(TEXT_COLOR);

        JButton yesButton = new JButton("Confirm");
        JButton noButton = new JButton("Cancel");

        stylePrimaryButton(yesButton);
        styleSecondaryButton(noButton);

        yesButton.addActionListener(e -> {
            confirmed[0] = true;
            dialog.dispose();
        });

        noButton.addActionListener(
                e -> dialog.dispose()
        );

        JPanel buttons = new JPanel(
                new FlowLayout(FlowLayout.RIGHT)
        );

        buttons.setOpaque(false);
        buttons.add(noButton);
        buttons.add(yesButton);

        panel.add(label, BorderLayout.CENTER);
        panel.add(buttons, BorderLayout.SOUTH);

        dialog.add(panel);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.getRootPane().setDefaultButton(yesButton);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(420, 190));
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);

        return confirmed[0];
    }

    // Gradient backgrounds for existing panels and new panels.
    private static void applyGradient(JPanel panel, Color start, Color end) {
        panel.setOpaque(true);
        panel.setUI(new javax.swing.plaf.basic.BasicPanelUI() {
            @Override
            public void paint(Graphics g, JComponent c) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setPaint(new LinearGradientPaint(0f, 0f,
                        Math.max(1, c.getWidth()), Math.max(1, c.getHeight()),
                        new float[]{0f, 0.55f, 1f},
                        new Color[]{start, blend(start, end, 0.35f), end}));
                g2.fillRect(0, 0, c.getWidth(), c.getHeight());
                g2.dispose();
            }
        });
    }

    public static JPanel createGradientPanel() {
        JPanel panel = new JPanel();
        stylePanel(panel);
        return panel;
    }

    // Dashboard building blocks (optional for new screens).
    public static JPanel createSidebar() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        applyGradient(panel, new Color(0x112039), new Color(0x1D4271));
        panel.setBorder(new EmptyBorder(24, 16, 24, 16));
        return panel;
    }

    public static JPanel createCard(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        styleCard(panel);
        return panel;
    }

    public static void styleNavigationButton(JButton button, boolean active) {
        if (active) stylePrimaryButton(button);
        else styleSecondaryButton(button);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
    }

    public static void styleScrollPane(JScrollPane pane) {
        pane.setBorder(new LineBorder(BORDER_COLOR, 1, true));
        pane.getViewport().setBackground(SURFACE_COLOR);
        for (JScrollBar bar : new JScrollBar[]{pane.getVerticalScrollBar(), pane.getHorizontalScrollBar()}) {
            bar.setUnitIncrement(16);
            bar.setUI(new javax.swing.plaf.basic.BasicScrollBarUI() {
                @Override protected void configureScrollBarColors() {
                    thumbColor = new Color(0x6088BA);
                    trackColor = BACKGROUND_COLOR;
                }
                @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
                    if (r.isEmpty() || !c.isEnabled()) return;
                    Graphics2D copy = (Graphics2D) g.create();
                    copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    copy.setColor(thumbColor);
                    copy.fillRoundRect(r.x+2, r.y+2, Math.max(0,r.width-4), Math.max(0,r.height-4), 8, 8);
                    copy.dispose();
                }
            });
        }
    }

    private static Color blend(Color a, Color b, float t) {
        return new Color(Math.round(a.getRed()*(1-t)+b.getRed()*t),
                Math.round(a.getGreen()*(1-t)+b.getGreen()*t),
                Math.round(a.getBlue()*(1-t)+b.getBlue()*t));
    }

    // Shared styling helpers
    private static Border inputBorder(Color color) {
        return new CompoundBorder(new LineBorder(color, 1, true), new EmptyBorder(9, 12, 9, 12));
    }

    private static void styleButton(JButton button, Color normal, Color hover, Color text, Color border) {
        button.setFont(BUTTON_FONT);
        button.setForeground(text);
        button.setBackground(normal);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(12, 22, 12, 22));
        button.setRolloverEnabled(true);
        button.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
            @Override public void paint(Graphics g, JComponent c) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                ButtonModel model = button.getModel();
                Color fill = !button.isEnabled() ? new Color(0x466487) : model.isPressed() ? hover.darker() : model.isRollover() ? hover : normal;
                Color end = !button.isEnabled() ? fill : normal.equals(PRIMARY_COLOR) ? new Color(0x2053B4) : fill.darker();
                g2.setPaint(new GradientPaint(0, 0, fill, c.getWidth(), c.getHeight(), end));
                g2.fillRoundRect(0, 0, c.getWidth()-1, c.getHeight()-1, 12, 12);
                g2.setColor(border);
                g2.drawRoundRect(0, 0, c.getWidth()-1, c.getHeight()-1, 12, 12);
                if (button.hasFocus()) {
                    g2.setColor(text);
                    g2.drawRoundRect(3, 3, c.getWidth()-7, c.getHeight()-7, 9, 9);
                }
                g2.dispose();
                super.paint(g, c);
            }
        });
    }

    private static String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\n", "<br>");
    }
}
