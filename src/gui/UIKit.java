package gui;

import java.awt.*;
import java.awt.event.*;
import java.util.Locale;
import java.util.Set;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.BasicPanelUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicSpinnerUI;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import javax.swing.plaf.basic.ComboPopup;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

public final class UIKit {

    private UIKit() {
    }

    // Modern dark medical SaaS palette
    public static final Color GRADIENT_START = new Color(0x0F172A);
    public static final Color GRADIENT_END = new Color(0x16243B);

    public static final Color BACKGROUND_COLOR = new Color(0x0F172A);
    public static final Color SURFACE_COLOR = new Color(0x18253A);
    public static final Color SURFACE_ALT = new Color(0x1E2E47);
    public static final Color SURFACE_HOVER = new Color(0x233552);
    public static final Color HEADER_BG = new Color(0x131E31);
    public static final Color SIDEBAR_START = new Color(0x0B1220);
    public static final Color SIDEBAR_END = new Color(0x111C30);

    public static final Color PRIMARY_COLOR = new Color(0x2563EB);
    public static final Color PRIMARY_HOVER = new Color(0x3B82F6);
    public static final Color ACCENT_COLOR = new Color(0x38BDF8);

    public static final Color TEXT_COLOR = new Color(0xF1F5F9);
    public static final Color SECONDARY_TEXT = new Color(0x94A3B8);
    public static final Color MUTED_TEXT = new Color(0x64748B);
    public static final Color BORDER_COLOR = new Color(0x2C3F5B);

    public static final Color SUCCESS_COLOR = new Color(0x34D399);
    public static final Color ERROR_COLOR = new Color(0xF87171);
    public static final Color DANGER_FILL = new Color(0xDC2626);
    public static final Color DANGER_HOVER = new Color(0xEF4444);
    public static final Color WARNING_COLOR = new Color(0xFBBF24);
    public static final Color INFO_COLOR = new Color(0x60A5FA);
    public static final Color VIOLET_COLOR = new Color(0xA78BFA);

    private static final String FONT_FAMILY = resolveFontFamily();

    public static final Font TITLE_FONT = new Font(FONT_FAMILY, Font.BOLD, 24);
    public static final Font HEADING_FONT = new Font(FONT_FAMILY, Font.BOLD, 16);
    public static final Font BODY_FONT = new Font(FONT_FAMILY, Font.PLAIN, 13);
    public static final Font SMALL_FONT = new Font(FONT_FAMILY, Font.PLAIN, 12);
    public static final Font BUTTON_FONT = new Font(FONT_FAMILY, Font.BOLD, 13);

    public enum Glyph {
        CROSS, DASHBOARD, USERS, DOCTORS, PATIENTS, APPOINTMENTS, QUEUE,
        SCHEDULE, CONSULTATION, PHARMACY, BILLING, REPORTS, ACTIVITY,
        LOGOUT, CHECK, ALERT, CLOCK, WALLET, SEARCH, REFRESH, PLUS, INFO, ERROR
    }

    static {
        try {
            UIManager.put("ToolTip.background", SURFACE_ALT);
            UIManager.put("ToolTip.foreground", TEXT_COLOR);
            UIManager.put("ToolTip.border", new CompoundBorder(
                    new LineBorder(BORDER_COLOR, 1, true),
                    new EmptyBorder(5, 9, 5, 9)));
            UIManager.put("OptionPane.background", SURFACE_COLOR);
            UIManager.put("Panel.background", BACKGROUND_COLOR);
            UIManager.put("OptionPane.messageForeground", TEXT_COLOR);
            UIManager.put("ComboBox.selectionBackground", PRIMARY_COLOR);
            UIManager.put("ComboBox.selectionForeground", Color.WHITE);
        } catch (Throwable ignored) {
        }
    }

    private static String resolveFontFamily() {
        String[] preferred = {"Segoe UI", "SF Pro Text", "Inter", "Helvetica Neue", "Liberation Sans", "DejaVu Sans"};
        try {
            Set<String> available = Set.of(
                    GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
            for (String candidate : preferred) {
                if (available.contains(candidate)) return candidate;
            }
        } catch (Throwable ignored) {
        }
        return Font.SANS_SERIF;
    }

    public static Font font(int size, boolean bold) {
        return new Font(FONT_FAMILY, bold ? Font.BOLD : Font.PLAIN, size);
    }

    // ------------------------------------------------------------------ Buttons
    public static void stylePrimaryButton(JButton button) {
        styleButton(button, PRIMARY_COLOR, PRIMARY_HOVER, Color.WHITE, new Color(0x3B82F6), false);
    }

    public static void styleSecondaryButton(JButton button) {
        styleButton(button, SURFACE_ALT, SURFACE_HOVER, TEXT_COLOR, BORDER_COLOR, false);
    }

    public static void styleDangerButton(JButton button) {
        styleButton(button, DANGER_FILL, DANGER_HOVER, Color.WHITE, new Color(0xEF4444), false);
    }

    public static void styleGhostButton(JButton button) {
        styleButton(button, new Color(0, 0, 0, 0), SURFACE_ALT, SECONDARY_TEXT, new Color(0, 0, 0, 0), true);
    }

    public static void styleNavigationButton(JButton button, boolean active) {
        button.putClientProperty("UIKit.navActive", active);
        button.setFont(font(13, active));
        button.setForeground(active ? Color.WHITE : SECONDARY_TEXT);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setIconTextGap(10);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);
        button.setBorder(new EmptyBorder(10, 14, 10, 14));
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        button.setPreferredSize(new Dimension(200, 42));
        if (button.getClientProperty("UIKit.navInstalled") == null) {
            button.putClientProperty("UIKit.navInstalled", true);
            button.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
                @Override public void paint(Graphics g, JComponent c) {
                    AbstractButton b = (AbstractButton) c;
                    boolean isActive = Boolean.TRUE.equals(b.getClientProperty("UIKit.navActive"));
                    boolean hover = b.getModel().isRollover();
                    Graphics2D g2 = (Graphics2D) g.create();
                    smooth(g2);
                    int w = c.getWidth(), h = c.getHeight();
                    if (isActive) {
                        g2.setPaint(new GradientPaint(0, 0, new Color(37, 99, 235, 115), w, 0, new Color(56, 189, 248, 35)));
                        g2.fillRoundRect(0, 1, w - 1, h - 2, 10, 10);
                        g2.setColor(new Color(56, 189, 248, 120));
                        g2.drawRoundRect(0, 1, w - 1, h - 2, 10, 10);
                        g2.setColor(ACCENT_COLOR);
                        g2.fillRoundRect(0, 9, 4, h - 18, 4, 4);
                    } else if (hover) {
                        g2.setColor(new Color(255, 255, 255, 16));
                        g2.fillRoundRect(0, 1, w - 1, h - 2, 10, 10);
                    }
                    b.setForeground(isActive ? Color.WHITE : hover ? TEXT_COLOR : SECONDARY_TEXT);
                    g2.dispose();
                    super.paint(g, c);
                }
            });
        }
        button.repaint();
    }

    private static void styleButton(JButton button, Color normal, Color hover, Color text, Color border, boolean ghost) {
        button.setFont(BUTTON_FONT);
        button.setForeground(text);
        button.setBackground(normal);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(9, 16, 9, 16));
        button.setRolloverEnabled(true);
        button.putClientProperty("UIKit.btnNormal", normal);
        button.putClientProperty("UIKit.btnHover", hover);
        button.putClientProperty("UIKit.btnText", text);
        button.putClientProperty("UIKit.btnBorder", border);
        button.putClientProperty("UIKit.btnGhost", ghost);
        if (button.getClientProperty("UIKit.btnInstalled") == null) {
            button.putClientProperty("UIKit.btnInstalled", true);
            button.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
                @Override public void paint(Graphics g, JComponent c) {
                    AbstractButton b = (AbstractButton) c;
                    Color n = (Color) b.getClientProperty("UIKit.btnNormal");
                    Color hv = (Color) b.getClientProperty("UIKit.btnHover");
                    Color tx = (Color) b.getClientProperty("UIKit.btnText");
                    Color bd = (Color) b.getClientProperty("UIKit.btnBorder");
                    boolean isGhost = Boolean.TRUE.equals(b.getClientProperty("UIKit.btnGhost"));

                    Graphics2D g2 = (Graphics2D) g.create();
                    smooth(g2);
                    int w = c.getWidth(), h = c.getHeight();
                    ButtonModel model = b.getModel();

                    if (!b.isEnabled()) {
                        g2.setColor(new Color(30, 41, 59, 175));
                        g2.fillRoundRect(0, 0, w - 1, h - 1, 10, 10);
                        g2.setColor(new Color(71, 85, 105, 140));
                        g2.drawRoundRect(0, 0, w - 1, h - 1, 10, 10);
                    } else {
                        Color fill = model.isPressed() ? darken(hv, 0.14f) : model.isRollover() ? hv : n;
                        if (fill.getAlpha() > 0) {
                            Color end = n.equals(PRIMARY_COLOR) ? darken(fill, 0.14f)
                                    : n.equals(DANGER_FILL) ? darken(fill, 0.14f) : fill;
                            g2.setPaint(new GradientPaint(0, 0, fill, 0, h, end));
                            g2.fillRoundRect(0, 0, w - 1, h - 1, 10, 10);
                        }
                        if (!isGhost && bd.getAlpha() > 0) {
                            g2.setColor(model.isRollover() ? brighten(bd, 0.18f) : bd);
                            g2.drawRoundRect(0, 0, w - 1, h - 1, 10, 10);
                        }
                        if (model.isRollover() && !isGhost) {
                            g2.setColor(new Color(255, 255, 255, 22));
                            g2.drawLine(10, 1, w - 11, 1);
                        }
                        if (b.hasFocus() && !isGhost) {
                            g2.setColor(new Color(56, 189, 248, 170));
                            g2.drawRoundRect(2, 2, w - 5, h - 5, 8, 8);
                        }
                    }
                    g2.dispose();
                    super.paint(g, c);
                }

                @Override protected void paintText(Graphics g, AbstractButton b, Rectangle textRect, String text) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    smooth(g2);
                    g2.setFont(b.getFont());
                    FontMetrics fm = g2.getFontMetrics();
                    Color tx = (Color) b.getClientProperty("UIKit.btnText");
                    g2.setColor(b.isEnabled() ? (tx == null ? TEXT_COLOR : tx) : new Color(0x7C90AB));
                    int mnemonic = b.getDisplayedMnemonicIndex();
                    if (mnemonic >= 0 && b.isEnabled()) {
                        g2.drawString(text, textRect.x, textRect.y + fm.getAscent());
                    } else {
                        g2.drawString(text, textRect.x, textRect.y + fm.getAscent());
                    }
                    g2.dispose();
                }
            });
        }
        button.repaint();
    }

    // ------------------------------------------------------------------ Inputs
    public static void styleTextField(JTextField field) {
        field.setFont(BODY_FONT);
        field.setForeground(TEXT_COLOR);
        field.setBackground(new Color(0x111C2F));
        field.setCaretColor(ACCENT_COLOR);
        field.setSelectionColor(PRIMARY_COLOR);
        field.setSelectedTextColor(Color.WHITE);
        field.setOpaque(true);
        field.setBorder(inputBorder(BORDER_COLOR));
        if (field.getClientProperty("UIKit.focus") == null) {
            field.putClientProperty("UIKit.focus", true);
            field.addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) {
                    field.setBorder(inputBorder(ACCENT_COLOR));
                }
                @Override public void focusLost(FocusEvent e) {
                    field.setBorder(inputBorder(BORDER_COLOR));
                }
            });
        }
    }

    public static void stylePasswordField(JPasswordField field) {
        styleTextField(field);
    }

    public static void styleTextArea(JTextArea area) {
        area.setFont(BODY_FONT);
        area.setForeground(TEXT_COLOR);
        area.setBackground(new Color(0x111C2F));
        area.setCaretColor(ACCENT_COLOR);
        area.setSelectionColor(PRIMARY_COLOR);
        area.setSelectedTextColor(Color.WHITE);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(new EmptyBorder(10, 12, 10, 12));
    }

    public static void styleCheckBox(JCheckBox box) {
        box.setFont(BODY_FONT);
        box.setForeground(TEXT_COLOR);
        box.setOpaque(false);
        box.setFocusPainted(false);
        box.setIconTextGap(8);
        box.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        box.setIcon(new Icon() {
            @Override public int getIconWidth() { return 16; }
            @Override public int getIconHeight() { return 16; }
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                AbstractButton b = (AbstractButton) c;
                boolean checked = b.isSelected();
                Graphics2D g2 = (Graphics2D) g.create();
                smooth(g2);
                if (checked) {
                    g2.setColor(PRIMARY_COLOR);
                    g2.fillRoundRect(x, y, 16, 16, 5, 5);
                    g2.setColor(ACCENT_COLOR);
                    g2.drawRoundRect(x, y, 15, 15, 5, 5);
                    g2.setColor(Color.WHITE);
                    g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawPolyline(new int[]{x + 4, x + 7, x + 12}, new int[]{y + 8, y + 11, y + 5}, 3);
                } else {
                    g2.setColor(new Color(0x111C2F));
                    g2.fillRoundRect(x, y, 16, 16, 5, 5);
                    g2.setColor(b.getModel().isRollover() ? ACCENT_COLOR : BORDER_COLOR);
                    g2.drawRoundRect(x, y, 15, 15, 5, 5);
                }
                g2.dispose();
            }
        });
    }

    public static void styleList(JList<?> list) {
        list.setFont(BODY_FONT);
        list.setBackground(SURFACE_COLOR);
        list.setForeground(TEXT_COLOR);
        list.setSelectionBackground(new Color(37, 99, 235, 160));
        list.setSelectionForeground(Color.WHITE);
        list.setFixedCellHeight(34);
    }

    public static void styleComboBox(JComboBox<?> comboBox) {
        comboBox.setFont(BODY_FONT);
        comboBox.setForeground(TEXT_COLOR);
        comboBox.setBackground(new Color(0x111C2F));
        comboBox.setFocusable(true);
        comboBox.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        comboBox.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(2, 6, 2, 2)));
        comboBox.setUI(new BasicComboBoxUI() {
            @Override protected JButton createArrowButton() {
                JButton btn = new JButton() {
                    @Override protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        smooth(g2);
                        g2.setColor(new Color(0x111C2F));
                        g2.fillRect(0, 0, getWidth(), getHeight());
                        int cx = getWidth() / 2;
                        int cy = getHeight() / 2;
                        g2.setColor(SECONDARY_TEXT);
                        g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        g2.drawLine(cx - 4, cy - 2, cx, cy + 2);
                        g2.drawLine(cx, cy + 2, cx + 4, cy - 2);
                        g2.dispose();
                    }
                };
                btn.setBorder(new EmptyBorder(0, 4, 0, 6));
                btn.setOpaque(true);
                btn.setBackground(new Color(0x111C2F));
                btn.setFocusPainted(false);
                return btn;
            }

            @Override protected ComboPopup createPopup() {
                BasicComboPopup popup = (BasicComboPopup) super.createPopup();
                popup.setBorder(new LineBorder(BORDER_COLOR, 1, true));
                JList<Object> list = popup.getList();
                list.setBackground(SURFACE_ALT);
                list.setForeground(TEXT_COLOR);
                list.setSelectionBackground(PRIMARY_COLOR);
                list.setSelectionForeground(Color.WHITE);
                list.setFont(BODY_FONT);
                return popup;
            }

            @Override public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
                g.setColor(new Color(0x111C2F));
                g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
            }
        });
        ListCellRenderer<?> existing = comboBox.getRenderer();
        comboBox.setRenderer((list, value, index, isSelected, cellHasFocus) -> {
            @SuppressWarnings("unchecked")
            Component comp = ((ListCellRenderer<Object>) existing)
                    .getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            if (comp instanceof JComponent jc) {
                jc.setBorder(new EmptyBorder(4, 8, 4, 8));
                jc.setFont(BODY_FONT);
                if (index < 0) {
                    jc.setBackground(new Color(0x111C2F));
                    jc.setForeground(TEXT_COLOR);
                } else {
                    jc.setBackground(isSelected ? PRIMARY_COLOR : SURFACE_ALT);
                    jc.setForeground(isSelected ? Color.WHITE : TEXT_COLOR);
                }
            }
            return comp;
        });
    }

    public static void styleSpinner(JSpinner spinner) {
        spinner.setFont(BODY_FONT);
        spinner.setOpaque(true);
        spinner.setBackground(new Color(0x111C2F));
        spinner.setBorder(new LineBorder(BORDER_COLOR, 1, true));
        spinner.setUI(new BasicSpinnerUI() {
            @Override protected Component createNextButton() {
                JButton b = makeSpinnerBtn(true);
                installNextButtonListeners(b);
                return b;
            }

            @Override protected Component createPreviousButton() {
                JButton b = makeSpinnerBtn(false);
                installPreviousButtonListeners(b);
                return b;
            }

            private JButton makeSpinnerBtn(boolean up) {
                JButton btn = new JButton() {
                    @Override protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        smooth(g2);
                        g2.setColor(getModel().isRollover() ? SURFACE_HOVER : SURFACE_ALT);
                        g2.fillRect(0, 0, getWidth(), getHeight());
                        int cx = getWidth() / 2, cy = getHeight() / 2;
                        g2.setColor(SECONDARY_TEXT);
                        g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        if (up) {
                            g2.drawLine(cx - 3, cy + 1, cx, cy - 2);
                            g2.drawLine(cx, cy - 2, cx + 3, cy + 1);
                        } else {
                            g2.drawLine(cx - 3, cy - 1, cx, cy + 2);
                            g2.drawLine(cx, cy + 2, cx + 3, cy - 1);
                        }
                        g2.dispose();
                    }
                };
                btn.setPreferredSize(new Dimension(22, 16));
                btn.setBorder(BorderFactory.createMatteBorder(up ? 0 : 1, 1, 0, 0, BORDER_COLOR));
                btn.setFocusPainted(false);
                btn.setContentAreaFilled(false);
                return btn;
            }
        });
        if (spinner.getEditor() instanceof JSpinner.DefaultEditor ed) {
            JFormattedTextField tf = ed.getTextField();
            tf.setFont(font(13, true));
            tf.setForeground(TEXT_COLOR);
            tf.setBackground(new Color(0x111C2F));
            tf.setCaretColor(ACCENT_COLOR);
            tf.setBorder(new EmptyBorder(6, 10, 6, 8));
            tf.setHorizontalAlignment(SwingConstants.CENTER);
        }
    }

    public static JPanel createSearchField(JTextField field, String tooltip) {
        styleTextField(field);
        field.setBorder(new EmptyBorder(8, 6, 8, 10));
        field.setToolTipText(tooltip);
        JPanel wrap = new JPanel(new BorderLayout(4, 0));
        wrap.setBackground(new Color(0x111C2F));
        wrap.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(0, 8, 0, 2)));
        JLabel icon = new JLabel(createGlyphIcon(Glyph.SEARCH, SECONDARY_TEXT, 16));
        wrap.add(icon, BorderLayout.WEST);
        wrap.add(field, BorderLayout.CENTER);
        field.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) {
                wrap.setBorder(new CompoundBorder(
                        new LineBorder(ACCENT_COLOR, 1, true),
                        new EmptyBorder(0, 8, 0, 2)));
            }
            @Override public void focusLost(FocusEvent e) {
                wrap.setBorder(new CompoundBorder(
                        new LineBorder(BORDER_COLOR, 1, true),
                        new EmptyBorder(0, 8, 0, 2)));
            }
        });
        return wrap;
    }

    // ------------------------------------------------------------------ Labels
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

    public static JLabel createBadge(String text, Color fg, Color bg) {
        JLabel badge = new JLabel(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                smooth(g2);
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        badge.setFont(font(11, true));
        badge.setForeground(fg);
        badge.setOpaque(false);
        badge.setHorizontalAlignment(SwingConstants.CENTER);
        badge.setBorder(new EmptyBorder(4, 10, 4, 10));
        return badge;
    }

    // ------------------------------------------------------------------ Containers
    public static void stylePanel(JPanel panel) {
        panel.setBackground(BACKGROUND_COLOR);
        applyGradient(panel, GRADIENT_START, GRADIENT_END);
    }

    public static void styleCard(JPanel panel) {
        panel.setOpaque(false);
        panel.setBackground(SURFACE_COLOR);
        panel.setUI(new BasicPanelUI() {
            @Override public void paint(Graphics g, JComponent c) {
                Graphics2D g2 = (Graphics2D) g.create();
                smooth(g2);
                int w = c.getWidth(), h = c.getHeight();
                g2.setPaint(new LinearGradientPaint(0f, 0f, 0f, Math.max(1, h),
                        new float[]{0f, 1f},
                        new Color[]{new Color(0x1C2B44), new Color(0x162236)}));
                g2.fillRoundRect(0, 0, w - 1, h - 1, 14, 14);
                g2.setColor(new Color(255, 255, 255, 16));
                g2.drawLine(14, 1, w - 15, 1);
                g2.setColor(BORDER_COLOR);
                g2.drawRoundRect(0, 0, w - 1, h - 1, 14, 14);
                g2.dispose();
            }
        });
        panel.setBorder(new EmptyBorder(16, 18, 16, 18));
    }

    public static JPanel createGradientPanel() {
        JPanel panel = new JPanel();
        stylePanel(panel);
        return panel;
    }

    public static JPanel createSidebar() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(true);
        panel.setUI(new BasicPanelUI() {
            @Override public void paint(Graphics g, JComponent c) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setPaint(new LinearGradientPaint(0f, 0f, 0f, Math.max(1, c.getHeight()),
                        new float[]{0f, 1f},
                        new Color[]{SIDEBAR_START, SIDEBAR_END}));
                g2.fillRect(0, 0, c.getWidth(), c.getHeight());
                g2.setColor(BORDER_COLOR);
                g2.drawLine(c.getWidth() - 1, 0, c.getWidth() - 1, c.getHeight());
                g2.dispose();
            }
        });
        panel.setBorder(new EmptyBorder(20, 14, 18, 14));
        return panel;
    }

    public static JPanel createCard(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        styleCard(panel);
        return panel;
    }

    public static JPanel createKpiCard(String title, JLabel valueLabel, Color accent, Glyph glyph) {
        JPanel card = createCard(new BorderLayout(12, 0));
        card.setBorder(new EmptyBorder(14, 16, 14, 16));
        JPanel iconWrap = new JPanel(new GridBagLayout());
        iconWrap.setOpaque(false);
        iconWrap.add(createIconBadge(glyph, accent, withAlpha(accent, 34), 42));

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel label = new JLabel(title);
        label.setFont(font(12, false));
        label.setForeground(SECONDARY_TEXT);
        valueLabel.setFont(font(24, true));
        valueLabel.setForeground(TEXT_COLOR);
        text.add(label);
        text.add(Box.createVerticalStrut(4));
        text.add(valueLabel);

        card.add(iconWrap, BorderLayout.LINE_START);
        card.add(text, BorderLayout.CENTER);
        return card;
    }

    public static void styleTabbedPane(JTabbedPane tabs) {
        tabs.setFont(font(13, true));
        tabs.setForeground(TEXT_COLOR);
        tabs.setBackground(BACKGROUND_COLOR);
        tabs.setOpaque(false);
        tabs.setUI(new BasicTabbedPaneUI() {
            @Override protected void installDefaults() {
                super.installDefaults();
                tabInsets = new Insets(9, 16, 10, 16);
                selectedTabPadInsets = new Insets(0, 0, 0, 0);
                tabAreaInsets = new Insets(0, 0, 8, 0);
                contentBorderInsets = new Insets(0, 0, 0, 0);
                focus = new Color(0, 0, 0, 0);
            }

            @Override protected void paintTabBackground(Graphics g, int placement, int index,
                                                        int x, int y, int width, int height, boolean selected) {
                Graphics2D g2 = (Graphics2D) g.create();
                smooth(g2);
                if (selected) {
                    g2.setColor(new Color(37, 99, 235, 110));
                    g2.fillRoundRect(x + 2, y + 1, width - 4, height - 3, 10, 10);
                    g2.setColor(new Color(56, 189, 248, 90));
                    g2.drawRoundRect(x + 2, y + 1, width - 4, height - 3, 10, 10);
                } else {
                    g2.setColor(new Color(255, 255, 255, 8));
                    g2.fillRoundRect(x + 2, y + 1, width - 4, height - 3, 10, 10);
                }
                g2.dispose();
            }

            @Override protected void paintText(Graphics g, int tabPlacement, Font font, FontMetrics metrics,
                                               int tabIndex, String title, Rectangle textRect, boolean isSelected) {
                g.setFont(font);
                g.setColor(isSelected ? Color.WHITE : SECONDARY_TEXT);
                g.drawString(title, textRect.x, textRect.y + metrics.getAscent());
            }

            @Override protected void paintTabBorder(Graphics g, int placement, int index,
                                                    int x, int y, int width, int height, boolean selected) {
                if (selected) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    smooth(g2);
                    g2.setColor(ACCENT_COLOR);
                    g2.fillRoundRect(x + 12, y + height - 4, Math.max(0, width - 24), 2, 2, 2);
                    g2.dispose();
                }
            }

            @Override protected void paintContentBorder(Graphics g, int placement, int selectedIndex) {
            }

            @Override protected void paintFocusIndicator(Graphics g, int tabPlacement, Rectangle[] rects,
                                                         int tabIndex, Rectangle iconRect, Rectangle textRect,
                                                         boolean isSelected) {
            }
        });
    }

    // ------------------------------------------------------------------ Tables & Scroll
    public static void styleTable(JTable table) {
        table.setFont(BODY_FONT);
        table.setForeground(TEXT_COLOR);
        table.setBackground(SURFACE_COLOR);
        table.setSelectionBackground(new Color(37, 99, 235, 165));
        table.setSelectionForeground(Color.WHITE);
        table.setRowHeight(42);
        table.setGridColor(new Color(0x24344D));
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFillsViewportHeight(true);

        final int[] hoveredRow = {-1};
        if (table.getClientProperty("UIKit.hoverInstalled") == null) {
            table.putClientProperty("UIKit.hoverInstalled", true);
            table.putClientProperty("UIKit.hoveredRow", hoveredRow);
            table.addMouseMotionListener(new MouseMotionAdapter() {
                @Override public void mouseMoved(MouseEvent e) {
                    int r = table.rowAtPoint(e.getPoint());
                    if (r != hoveredRow[0]) {
                        hoveredRow[0] = r;
                        table.repaint();
                    }
                }
            });
            table.addMouseListener(new MouseAdapter() {
                @Override public void mouseExited(MouseEvent e) {
                    if (hoveredRow[0] != -1) {
                        hoveredRow[0] = -1;
                        table.repaint();
                    }
                }
            });
        }

        table.setDefaultRenderer(Object.class, createTableCellRenderer(hoveredRow, SwingConstants.LEFT));

        JTableHeader header = table.getTableHeader();
        if (header == null) return;
        header.setFont(font(12, true));
        header.setForeground(SECONDARY_TEXT);
        header.setBackground(HEADER_BG);
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(0, 42));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object value,
                                                                   boolean selected, boolean focused,
                                                                   int row, int column) {
                super.getTableCellRendererComponent(t, value, false, false, row, column);
                setFont(font(11, true));
                setForeground(SECONDARY_TEXT);
                setBackground(HEADER_BG);
                setText(value == null ? "" : value.toString().toUpperCase(Locale.ROOT));
                setBorder(new CompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR),
                        new EmptyBorder(0, 12, 0, 10)));
                setHorizontalAlignment(SwingConstants.LEFT);
                return this;
            }
        });
    }

    private static DefaultTableCellRenderer createTableCellRenderer(int[] hoveredRow, int align) {
        return new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object value,
                                                                   boolean selected, boolean focused,
                                                                   int row, int column) {
                super.getTableCellRendererComponent(t, value, selected, false, row, column);
                setHorizontalAlignment(align);
                setFont(BODY_FONT);
                if (selected) {
                    setBackground(new Color(37, 99, 235, 165));
                    setForeground(Color.WHITE);
                } else if (hoveredRow != null && row == hoveredRow[0]) {
                    setBackground(SURFACE_HOVER);
                    setForeground(TEXT_COLOR);
                } else {
                    setBackground(row % 2 == 0 ? SURFACE_COLOR : new Color(0x1C2B42));
                    setForeground(TEXT_COLOR);
                }
                setBorder(new EmptyBorder(0, 12, 0, 10));
                return this;
            }
        };
    }

    public static DefaultTableCellRenderer createStatusBadgeRenderer() {
        return new DefaultTableCellRenderer() {
            private Color pillFg;
            private Color pillBg;
            private String badgeText;

            @Override public Component getTableCellRendererComponent(JTable t, Object value,
                                                                   boolean selected, boolean focused,
                                                                   int row, int column) {
                super.getTableCellRendererComponent(t, value, selected, false, row, column);
                int[] hover = (int[]) t.getClientProperty("UIKit.hoveredRow");
                if (selected) {
                    setBackground(new Color(37, 99, 235, 165));
                } else if (hover != null && row == hover[0]) {
                    setBackground(SURFACE_HOVER);
                } else {
                    setBackground(row % 2 == 0 ? SURFACE_COLOR : new Color(0x1C2B42));
                }
                String raw = value == null ? "" : value.toString().trim();
                String key = raw.toLowerCase(Locale.ROOT).replace('_', ' ');
                badgeText = switch (key) {
                    case "true" -> "Active";
                    case "false" -> "Inactive";
                    case "in progress" -> "In progress";
                    case "checked in" -> "Checked in";
                    case "no show" -> "No-show";
                    default -> raw.isEmpty() ? "" :
                            Character.toUpperCase(key.charAt(0)) + key.substring(1);
                };
                switch (key) {
                    case "active", "true", "completed", "paid", "in stock", "dispensed" -> {
                        pillFg = SUCCESS_COLOR;
                        pillBg = new Color(16, 185, 129, 42);
                    }
                    case "pending", "waiting", "checked in", "partial", "partially paid", "low stock", "high" -> {
                        pillFg = WARNING_COLOR;
                        pillBg = new Color(245, 158, 11, 42);
                    }
                    case "inactive", "false", "cancelled", "rejected", "unpaid", "out of stock", "no show", "urgent" -> {
                        pillFg = ERROR_COLOR;
                        pillBg = new Color(239, 68, 68, 42);
                    }
                    case "in progress", "doctor" -> {
                        pillFg = VIOLET_COLOR;
                        pillBg = new Color(167, 139, 250, 42);
                    }
                    case "booked", "called", "normal", "admin", "receptionist", "pharmacist", "accountant" -> {
                        pillFg = ACCENT_COLOR;
                        pillBg = new Color(56, 189, 248, 38);
                    }
                    default -> {
                        pillFg = SECONDARY_TEXT;
                        pillBg = new Color(148, 163, 184, 34);
                    }
                }
                setText(badgeText);
                setBorder(new EmptyBorder(0, 12, 0, 10));
                return this;
            }

            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                smooth(g2);
                g2.setColor(getBackground());
                g2.fillRect(0, 0, getWidth(), getHeight());
                if (badgeText != null && !badgeText.isEmpty()) {
                    g2.setFont(font(11, true));
                    FontMetrics fm = g2.getFontMetrics();
                    int pw = Math.min(getWidth() - 16, fm.stringWidth(badgeText) + 18);
                    int ph = 24;
                    int x = 10;
                    int y = (getHeight() - ph) / 2;
                    g2.setColor(pillBg);
                    g2.fillRoundRect(x, y, pw, ph, ph, ph);
                    g2.setColor(withAlpha(pillFg, 110));
                    g2.drawRoundRect(x, y, pw, ph, ph, ph);
                    g2.setColor(pillFg);
                    g2.clipRect(x + 2, y, Math.max(0, pw - 4), ph);
                    g2.drawString(badgeText, x + 9, y + (ph - fm.getHeight()) / 2 + fm.getAscent());
                }
                g2.dispose();
            }
        };
    }

    public static void styleScrollPane(JScrollPane pane) {
        pane.setBorder(new LineBorder(BORDER_COLOR, 1, true));
        pane.getViewport().setBackground(SURFACE_COLOR);
        pane.setOpaque(false);
        JPanel corner = new JPanel();
        corner.setBackground(HEADER_BG);
        pane.setCorner(JScrollPane.UPPER_RIGHT_CORNER, corner);
        for (JScrollBar bar : new JScrollBar[]{pane.getVerticalScrollBar(), pane.getHorizontalScrollBar()}) {
            bar.setUnitIncrement(16);
            bar.setPreferredSize(bar.getOrientation() == Adjustable.VERTICAL
                    ? new Dimension(10, 0) : new Dimension(0, 10));
            bar.setUI(new BasicScrollBarUI() {
                @Override protected void configureScrollBarColors() {
                    thumbColor = new Color(0x3B5374);
                    trackColor = BACKGROUND_COLOR;
                }

                @Override protected JButton createDecreaseButton(int orientation) {
                    return zeroButton();
                }

                @Override protected JButton createIncreaseButton(int orientation) {
                    return zeroButton();
                }

                private JButton zeroButton() {
                    JButton b = new JButton();
                    b.setPreferredSize(new Dimension(0, 0));
                    return b;
                }

                @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
                    g.setColor(SURFACE_COLOR);
                    g.fillRect(r.x, r.y, r.width, r.height);
                }

                @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
                    if (r.isEmpty() || !c.isEnabled()) return;
                    Graphics2D copy = (Graphics2D) g.create();
                    smooth(copy);
                    copy.setColor(isDragging || isThumbRollover() ? new Color(0x5B7DA8) : thumbColor);
                    copy.fillRoundRect(r.x + 2, r.y + 2,
                            Math.max(0, r.width - 4), Math.max(0, r.height - 4), 8, 8);
                    copy.dispose();
                }
            });
        }
    }

    // ------------------------------------------------------------------ Vector Icons
    public static Icon createGlyphIcon(Glyph glyph, Color color, int size) {
        return new Icon() {
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                smooth(g2);
                g2.translate(x, y);
                double s = size / 20.0;
                g2.scale(s, s);
                drawGlyph(g2, glyph, color);
                g2.dispose();
            }
        };
    }

    public static JComponent createIconBadge(Glyph glyph, Color ink, Color bg, int size) {
        return new JComponent() {
            @Override public Dimension getPreferredSize() { return new Dimension(size, size); }
            @Override public Dimension getMinimumSize() { return new Dimension(size, size); }
            @Override public Dimension getMaximumSize() { return new Dimension(size, size); }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                smooth(g2);
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                double s = (size * 0.56) / 20.0;
                double offset = (size - 20.0 * s) / 2.0;
                g2.translate(offset, offset);
                g2.scale(s, s);
                drawGlyph(g2, glyph, ink);
                g2.dispose();
            }
        };
    }

    private static void drawGlyph(Graphics2D g2, Glyph glyph, Color color) {
        g2.setColor(color);
        g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (glyph) {
            case CROSS -> {
                g2.fillRoundRect(8, 3, 4, 14, 2, 2);
                g2.fillRoundRect(3, 8, 14, 4, 2, 2);
            }
            case DASHBOARD -> {
                g2.drawRoundRect(3, 3, 6, 6, 2, 2);
                g2.drawRoundRect(11, 3, 6, 6, 2, 2);
                g2.drawRoundRect(3, 11, 6, 6, 2, 2);
                g2.drawRoundRect(11, 11, 6, 6, 2, 2);
            }
            case USERS -> {
                g2.drawOval(5, 3, 6, 6);
                g2.drawArc(2, 11, 12, 9, 0, 180);
                g2.drawOval(12, 5, 4, 4);
                g2.drawArc(11, 11, 7, 7, 10, 110);
            }
            case DOCTORS -> {
                g2.drawOval(6, 3, 8, 8);
                g2.drawArc(3, 12, 14, 8, 0, 180);
                g2.drawLine(10, 13, 10, 17);
                g2.drawLine(8, 15, 12, 15);
            }
            case PATIENTS -> {
                g2.drawOval(6, 3, 8, 8);
                g2.drawArc(3, 12, 14, 8, 0, 180);
            }
            case APPOINTMENTS, SCHEDULE -> {
                g2.drawRoundRect(3, 4, 14, 13, 2, 2);
                g2.drawLine(3, 8, 17, 8);
                g2.drawLine(7, 2, 7, 5);
                g2.drawLine(13, 2, 13, 5);
                g2.fillOval(7, 11, 2, 2);
                g2.fillOval(11, 11, 2, 2);
            }
            case QUEUE -> {
                g2.drawLine(4, 5, 16, 5);
                g2.drawLine(4, 10, 16, 10);
                g2.drawLine(4, 15, 12, 15);
                g2.fillOval(14, 13, 4, 4);
            }
            case CONSULTATION -> {
                g2.drawRoundRect(3, 4, 14, 13, 2, 2);
                g2.drawPolyline(new int[]{6, 8, 9, 11, 13, 15}, new int[]{10, 10, 7, 13, 10, 10}, 6);
            }
            case PHARMACY -> {
                Graphics2D r = (Graphics2D) g2.create();
                r.rotate(-Math.PI / 4, 10, 10);
                r.drawRoundRect(2, 6, 16, 8, 8, 8);
                r.drawLine(10, 6, 10, 14);
                r.dispose();
            }
            case BILLING, WALLET -> {
                g2.drawRoundRect(3, 5, 14, 11, 2, 2);
                g2.drawLine(3, 9, 17, 9);
                g2.drawLine(6, 13, 10, 13);
            }
            case REPORTS -> {
                g2.drawLine(3, 16, 17, 16);
                g2.drawLine(6, 16, 6, 10);
                g2.drawLine(10, 16, 10, 6);
                g2.drawLine(14, 16, 14, 8);
            }
            case ACTIVITY -> {
                g2.drawPolyline(new int[]{2, 6, 8, 12, 14, 18}, new int[]{10, 10, 4, 16, 10, 10}, 6);
            }
            case LOGOUT -> {
                g2.drawArc(2, 3, 10, 14, 70, 220);
                g2.drawLine(9, 10, 17, 10);
                g2.drawLine(14, 7, 17, 10);
                g2.drawLine(14, 13, 17, 10);
            }
            case CHECK -> {
                g2.drawLine(4, 10, 8, 14);
                g2.drawLine(8, 14, 16, 6);
            }
            case ALERT -> {
                g2.drawPolygon(new int[]{10, 18, 2}, new int[]{3, 17, 17}, 3);
                g2.drawLine(10, 8, 10, 12);
                g2.fillOval(9, 14, 2, 2);
            }
            case ERROR -> {
                g2.drawOval(3, 3, 14, 14);
                g2.drawLine(7, 7, 13, 13);
                g2.drawLine(13, 7, 7, 13);
            }
            case INFO -> {
                g2.drawOval(3, 3, 14, 14);
                g2.fillOval(9, 6, 2, 2);
                g2.drawLine(10, 10, 10, 14);
            }
            case CLOCK -> {
                g2.drawOval(3, 3, 14, 14);
                g2.drawLine(10, 6, 10, 10);
                g2.drawLine(10, 10, 13, 12);
            }
            case SEARCH -> {
                g2.drawOval(3, 3, 10, 10);
                g2.drawLine(12, 12, 17, 17);
            }
            case REFRESH -> {
                g2.drawArc(3, 3, 14, 14, 45, 290);
                g2.drawLine(15, 3, 15, 7);
                g2.drawLine(11, 7, 15, 7);
            }
            case PLUS -> {
                g2.drawLine(10, 4, 10, 16);
                g2.drawLine(4, 10, 16, 10);
            }
        }
    }

    // ------------------------------------------------------------------ Dialogs
    private static void showMessage(Component parent, String title, String message, Color accentColor, Glyph glyph) {
        Window owner = parent instanceof Window ? (Window) parent
                : parent == null ? null : SwingUtilities.getWindowAncestor(parent);

        JDialog dialog = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        applyGradient(root, GRADIENT_START, GRADIENT_END);
        root.setBorder(new EmptyBorder(22, 24, 20, 24));

        JPanel header = new JPanel(new BorderLayout(14, 0));
        header.setOpaque(false);
        header.add(createIconBadge(glyph, accentColor, withAlpha(accentColor, 38), 44), BorderLayout.WEST);

        JPanel textCol = new JPanel();
        textCol.setOpaque(false);
        textCol.setLayout(new BoxLayout(textCol, BoxLayout.Y_AXIS));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(font(17, true));
        titleLabel.setForeground(TEXT_COLOR);
        JLabel messageLabel = new JLabel("<html><div style='width:310px;'>" + escapeHtml(message) + "</div></html>");
        messageLabel.setFont(BODY_FONT);
        messageLabel.setForeground(SECONDARY_TEXT);
        textCol.add(titleLabel);
        textCol.add(Box.createVerticalStrut(6));
        textCol.add(messageLabel);
        header.add(textCol, BorderLayout.CENTER);

        JButton okButton = new JButton("OK");
        stylePrimaryButton(okButton);
        okButton.addActionListener(e -> dialog.dispose());

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        footer.add(okButton);

        root.add(header, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);

        JPanel accentBar = new JPanel();
        accentBar.setBackground(accentColor);
        accentBar.setPreferredSize(new Dimension(0, 4));

        dialog.add(accentBar, BorderLayout.NORTH);
        dialog.add(root, BorderLayout.CENTER);
        bindEscape(dialog);
        dialog.getRootPane().setDefaultButton(okButton);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(410, 175));
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }

    public static void showSuccess(Component parent, String message) {
        showMessage(parent, "Success", message, SUCCESS_COLOR, Glyph.CHECK);
    }

    public static void showError(Component parent, String message) {
        showMessage(parent, "Error", message, ERROR_COLOR, Glyph.ERROR);
    }

    public static void showWarning(Component parent, String message) {
        showMessage(parent, "Warning", message, WARNING_COLOR, Glyph.ALERT);
    }

    public static void showInfo(Component parent, String message) {
        showMessage(parent, "Information", message, ACCENT_COLOR, Glyph.INFO);
    }

    public static boolean showConfirm(Component parent, String message) {
        Window owner = parent instanceof Window ? (Window) parent
                : parent == null ? null : SwingUtilities.getWindowAncestor(parent);

        JDialog dialog = new JDialog(owner, "Confirmation", Dialog.ModalityType.APPLICATION_MODAL);
        final boolean[] confirmed = {false};

        JPanel root = new JPanel(new BorderLayout(0, 18));
        applyGradient(root, GRADIENT_START, GRADIENT_END);
        root.setBorder(new EmptyBorder(22, 24, 20, 24));

        JPanel header = new JPanel(new BorderLayout(14, 0));
        header.setOpaque(false);
        header.add(createIconBadge(Glyph.ALERT, WARNING_COLOR, withAlpha(WARNING_COLOR, 36), 44), BorderLayout.WEST);

        JPanel textCol = new JPanel();
        textCol.setOpaque(false);
        textCol.setLayout(new BoxLayout(textCol, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Please confirm");
        title.setFont(font(17, true));
        title.setForeground(TEXT_COLOR);
        JLabel label = new JLabel("<html><div style='width:310px;'>" + escapeHtml(message) + "</div></html>");
        label.setFont(BODY_FONT);
        label.setForeground(SECONDARY_TEXT);
        textCol.add(title);
        textCol.add(Box.createVerticalStrut(6));
        textCol.add(label);
        header.add(textCol, BorderLayout.CENTER);

        JButton yesButton = new JButton("Confirm");
        JButton noButton = new JButton("Cancel");
        stylePrimaryButton(yesButton);
        styleSecondaryButton(noButton);

        yesButton.addActionListener(e -> {
            confirmed[0] = true;
            dialog.dispose();
        });
        noButton.addActionListener(e -> dialog.dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(noButton);
        buttons.add(yesButton);

        root.add(header, BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);

        JPanel bar = new JPanel();
        bar.setBackground(WARNING_COLOR);
        bar.setPreferredSize(new Dimension(0, 4));

        dialog.add(bar, BorderLayout.NORTH);
        dialog.add(root, BorderLayout.CENTER);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        bindEscape(dialog);
        dialog.getRootPane().setDefaultButton(yesButton);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(420, 175));
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);

        return confirmed[0];
    }

    public static boolean showFormDialog(Component parent, String title, String subtitle,
                                         JComponent body, String confirmText) {
        Window owner = parent instanceof Window ? (Window) parent
                : parent == null ? null : SwingUtilities.getWindowAncestor(parent);

        JDialog dialog = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        final boolean[] accepted = {false};

        JPanel root = new JPanel(new BorderLayout(0, 16));
        applyGradient(root, GRADIENT_START, GRADIENT_END);
        root.setBorder(new EmptyBorder(20, 24, 18, 24));

        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        JLabel t = new JLabel(title);
        t.setFont(font(18, true));
        t.setForeground(TEXT_COLOR);
        head.add(t);
        if (subtitle != null && !subtitle.isBlank()) {
            head.add(Box.createVerticalStrut(4));
            JLabel sub = new JLabel(subtitle);
            sub.setFont(SMALL_FONT);
            sub.setForeground(SECONDARY_TEXT);
            head.add(sub);
        }

        JButton confirm = new JButton(confirmText);
        JButton cancel = new JButton("Cancel");
        stylePrimaryButton(confirm);
        styleSecondaryButton(cancel);
        confirm.addActionListener(e -> {
            accepted[0] = true;
            dialog.dispose();
        });
        cancel.addActionListener(e -> dialog.dispose());

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        footer.add(cancel);
        footer.add(confirm);

        root.add(head, BorderLayout.NORTH);
        root.add(body, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        bindEscape(dialog);
        dialog.getRootPane().setDefaultButton(confirm);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(440, 0));
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
        return accepted[0];
    }

    public static void bindEscape(JDialog dialog) {
        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    public static JLabel createEmptyState(String title, String subtitle) {
        JLabel label = new JLabel("<html><center><b style='color:#E2E8F0;font-size:13px;'>"
                + escapeHtml(title)
                + "</b><br><span style='color:#94A3B8;font-size:11px;'>"
                + escapeHtml(subtitle) + "</span></center></html>");
        label.setHorizontalAlignment(SwingConstants.CENTER);
        label.setVerticalAlignment(SwingConstants.CENTER);
        return label;
    }

    // ------------------------------------------------------------------ Helpers
    private static void applyGradient(JPanel panel, Color start, Color end) {
        panel.setOpaque(true);
        panel.setUI(new BasicPanelUI() {
            @Override public void paint(Graphics g, JComponent c) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setPaint(new LinearGradientPaint(0f, 0f,
                        Math.max(1, c.getWidth()), Math.max(1, c.getHeight()),
                        new float[]{0f, 0.55f, 1f},
                        new Color[]{start, blend(start, end, 0.45f), end}));
                g2.fillRect(0, 0, c.getWidth(), c.getHeight());
                g2.dispose();
            }
        });
    }

    private static Border inputBorder(Color color) {
        return new CompoundBorder(new LineBorder(color, 1, true), new EmptyBorder(8, 12, 8, 12));
    }

    public static Color withAlpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, alpha)));
    }

    private static Color blend(Color a, Color b, float t) {
        return new Color(
                Math.round(a.getRed() * (1 - t) + b.getRed() * t),
                Math.round(a.getGreen() * (1 - t) + b.getGreen() * t),
                Math.round(a.getBlue() * (1 - t) + b.getBlue() * t));
    }

    private static Color brighten(Color c, float amount) {
        return blend(c, Color.WHITE, amount);
    }

    private static Color darken(Color c, float amount) {
        return blend(c, Color.BLACK, amount);
    }

    private static void smooth(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
    }

    public static String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\n", "<br>");
    }
}
