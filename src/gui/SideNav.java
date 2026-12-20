package gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Left navigation: brand, grouped menu with icons, the signed-in user and a
 * log out button. The open page is highlighted and the first ten pages can be
 * opened with Ctrl+1 ... Ctrl+0.
 */
final class SideNav extends JPanel {
    private final Map<String, NavItem> items = new HashMap<>();
    private final List<NavItem> order = new ArrayList<>();
    private String pendingSection;
    private NavItem active;

    SideNav(String brand, String tagline) {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setOpaque(true);
        setBackground(UIKit.SIDEBAR_COLOR);
        setBorder(new EmptyBorder(20, 14, 16, 14));
        setPreferredSize(new Dimension(236, 0));

        add(brandRow(brand, tagline));
        add(Box.createVerticalStrut(18));
    }

    // ------------------------------------------------------------------ building
    void addSection(String title) {
        pendingSection = title;
    }

    void addItem(String key, String tooltip, Runnable action) {
        if (pendingSection != null) {
            if (!order.isEmpty()) add(Box.createVerticalStrut(10));
            JLabel label = new JLabel(pendingSection.toUpperCase());
            label.setFont(UIKit.SMALL_FONT.deriveFont(Font.BOLD, 11f));
            label.setForeground(UIKit.SIDEBAR_MUTED);
            label.setBorder(new EmptyBorder(0, 14, 5, 0));
            label.setAlignmentX(Component.LEFT_ALIGNMENT);
            add(label);
            pendingSection = null;
        }
        NavItem item = new NavItem(key, tooltip, action);
        order.add(item);
        items.put(key, item);
        item.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(item);
        add(Box.createVerticalStrut(2));

        int n = order.size();
        if (n <= 10) {
            int digit = n == 10 ? KeyEvent.VK_0 : KeyEvent.VK_1 + n - 1;
            KeyStroke stroke = KeyStroke.getKeyStroke(digit, InputEvent.CTRL_DOWN_MASK);
            String name = "open-" + key;
            getInputMap(WHEN_IN_FOCUSED_WINDOW).put(stroke, name);
            getActionMap().put(name, new AbstractAction() {
                @Override public void actionPerformed(ActionEvent e) { action.run(); }
            });
            item.shortcut = "Ctrl+" + (n == 10 ? 0 : n);
            item.setToolTipText(tooltip + "  (" + item.shortcut + ")");
        }
    }

    /** Adds the user card and the log out button at the bottom. */
    void finish(String username, String role, Runnable onLogout) {
        add(Box.createVerticalGlue());
        add(Box.createVerticalStrut(12));
        add(userCard(username, role));
        add(Box.createVerticalStrut(10));
        JButton logout = new JButton("Log out") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean hot = getModel().isRollover() || getModel().isPressed();
                g2.setColor(hot ? new Color(0x5B1A22) : new Color(255, 255, 255, 14));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.setColor(hot ? new Color(0xFCA5A5) : UIKit.SIDEBAR_TEXT);
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int cy = getHeight() / 2;
                // door with arrow
                g2.drawLine(18, cy - 7, 12, cy - 7);
                g2.drawLine(12, cy - 7, 12, cy + 7);
                g2.drawLine(12, cy + 7, 18, cy + 7);
                g2.drawLine(16, cy, 26, cy);
                g2.drawLine(23, cy - 3, 26, cy);
                g2.drawLine(23, cy + 3, 26, cy);
                g2.setFont(UIKit.BUTTON_FONT.deriveFont(14f));
                g2.drawString(getText(), 38, cy + g2.getFontMetrics().getAscent() / 2 - 1);
                if (hasFocus()) {
                    g2.setColor(UIKit.SIDEBAR_ACCENT);
                    g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 9, 9);
                }
                g2.dispose();
            }
        };
        logout.setContentAreaFilled(false);
        logout.setBorderPainted(false);
        logout.setFocusPainted(false);
        logout.setOpaque(false);
        logout.setRolloverEnabled(true);
        logout.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        logout.setToolTipText("Sign out of this account");
        logout.setAlignmentX(Component.LEFT_ALIGNMENT);
        logout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        logout.setPreferredSize(new Dimension(100, 42));
        logout.addActionListener(e -> onLogout.run());
        add(logout);
    }

    // ------------------------------------------------------------------ selection
    void select(String key) {
        NavItem next = items.get(key);
        if (next == null) return;
        if (active != null) {
            active.selected = false;
            active.repaint();
        }
        active = next;
        active.selected = true;
        active.repaint();
    }

    // ------------------------------------------------------------------ pieces
    private JComponent brandRow(String brand, String tagline) {
        JPanel row = new JPanel(new BorderLayout(11, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        row.setBorder(new EmptyBorder(0, 4, 0, 0));

        JComponent logo = new JComponent() {
            @Override public Dimension getPreferredSize() { return new Dimension(40, 40); }
            @Override protected void paintComponent(Graphics g) {
                g.drawImage(appIcon(40), 0, 0, null);
            }
        };
        JPanel words = new JPanel();
        words.setOpaque(false);
        words.setLayout(new BoxLayout(words, BoxLayout.Y_AXIS));
        JLabel name = new JLabel(brand);
        name.setFont(UIKit.HEADING_FONT);
        name.setForeground(Color.WHITE);
        JLabel sub = new JLabel(tagline);
        sub.setFont(UIKit.SMALL_FONT);
        sub.setForeground(UIKit.SIDEBAR_MUTED);
        words.add(Box.createVerticalGlue());
        words.add(name);
        words.add(sub);
        words.add(Box.createVerticalGlue());
        row.add(logo, BorderLayout.WEST);
        row.add(words, BorderLayout.CENTER);
        return row;
    }

    private JComponent userCard(String username, String role) {
        JPanel card = new JPanel(new BorderLayout(10, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(255, 255, 255, 14));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(9, 10, 9, 10));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));

        String letter = username == null || username.isEmpty() ? "?" : username.substring(0, 1).toUpperCase();
        JComponent avatar = new JComponent() {
            @Override public Dimension getPreferredSize() { return new Dimension(36, 36); }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(UIKit.PRIMARY_COLOR);
                g2.fillOval(0, 0, 35, 35);
                g2.setColor(Color.WHITE);
                g2.setFont(UIKit.BUTTON_FONT.deriveFont(15f));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(letter, (36 - fm.stringWidth(letter)) / 2, (36 - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        };
        JPanel words = new JPanel();
        words.setOpaque(false);
        words.setLayout(new BoxLayout(words, BoxLayout.Y_AXIS));
        JLabel n = new JLabel(username);
        n.setFont(UIKit.BUTTON_FONT.deriveFont(13f));
        n.setForeground(Color.WHITE);
        JLabel r = new JLabel(prettyRole(role));
        r.setFont(UIKit.SMALL_FONT);
        r.setForeground(UIKit.SIDEBAR_MUTED);
        words.add(Box.createVerticalGlue());
        words.add(n);
        words.add(r);
        words.add(Box.createVerticalGlue());
        card.add(avatar, BorderLayout.WEST);
        card.add(words, BorderLayout.CENTER);
        return card;
    }

    static String prettyRole(String role) {
        if (role == null || role.isEmpty()) return "";
        String lower = role.toLowerCase().replace('_', ' ');
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    /** Blue rounded square with a white cross; used as window icon and logo. */
    static BufferedImage appIcon(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0, 0, new Color(0x8B7CFF), size, size, new Color(0x5B4CE0)));
        g.fillRoundRect(0, 0, size, size, size * 3 / 10, size * 3 / 10);
        g.setColor(Color.WHITE);
        int arm = Math.max(2, size * 14 / 100);
        int len = size * 52 / 100;
        int c = size / 2;
        g.fillRoundRect(c - arm / 2, c - len / 2, arm, len, arm, arm);
        g.fillRoundRect(c - len / 2, c - arm / 2, len, arm, arm, arm);
        g.dispose();
        return img;
    }

    // ------------------------------------------------------------------ one menu entry
    private final class NavItem extends JButton {
        private final String key;
        private boolean selected;
        private String shortcut = "";

        NavItem(String key, String tooltip, Runnable action) {
            super(key);
            this.key = key;
            setToolTipText(tooltip);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            setPreferredSize(new Dimension(100, 42));
            getAccessibleContext().setAccessibleName(key);
            addActionListener(e -> action.run());
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            boolean hover = getModel().isRollover() || getModel().isPressed();
            if (selected) {
                g2.setColor(UIKit.SIDEBAR_ACTIVE);
                g2.fillRoundRect(0, 0, w - 1, h - 1, 10, 10);
                g2.setColor(UIKit.SIDEBAR_ACCENT);
                g2.fillRoundRect(0, 9, 4, h - 18, 4, 4);
            } else if (hover) {
                g2.setColor(UIKit.SIDEBAR_HOVER);
                g2.fillRoundRect(0, 0, w - 1, h - 1, 10, 10);
            }
            Color ink = selected ? Color.WHITE : hover ? Color.WHITE : UIKit.SIDEBAR_TEXT;
            g2.setColor(selected ? UIKit.SIDEBAR_ACCENT : ink);
            g2.translate(14, (h - 20) / 2);
            drawIcon(g2, key);
            g2.translate(-14, -(h - 20) / 2);

            g2.setColor(ink);
            g2.setFont(UIKit.BODY_FONT.deriveFont(selected ? Font.BOLD : Font.PLAIN, 14f));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(getText(), 46, (h - fm.getHeight()) / 2 + fm.getAscent());
            if (hasFocus() && !selected) {
                g2.setColor(UIKit.SIDEBAR_ACCENT);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(1, 1, w - 3, h - 3, 9, 9);
            }
            g2.dispose();
        }
    }

    // 20x20 line icons, drawn with the current colour
    private static void drawIcon(Graphics2D g, String key) {
        g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (key) {
            case "Dashboard" -> {
                g.drawRoundRect(2, 2, 6, 7, 2, 2);
                g.drawRoundRect(11, 2, 7, 4, 2, 2);
                g.drawRoundRect(11, 9, 7, 9, 2, 2);
                g.drawRoundRect(2, 12, 6, 6, 2, 2);
            }
            case "Users" -> {
                g.drawOval(3, 3, 7, 7);
                g.drawArc(1, 11, 11, 10, 0, 180);
                g.drawOval(12, 5, 5, 5);
                g.drawArc(11, 12, 8, 8, 0, 180);
            }
            case "Doctors" -> {
                g.drawOval(6, 2, 8, 8);
                g.drawLine(10, 11, 10, 11);
                g.drawArc(3, 12, 14, 14, 0, 180);
                g.drawLine(10, 14, 10, 18);
                g.drawLine(8, 16, 12, 16);
            }
            case "Patients" -> {
                g.drawOval(6, 2, 8, 8);
                g.drawArc(3, 12, 14, 14, 0, 180);
            }
            case "Appointments" -> {
                g.drawRoundRect(2, 4, 16, 14, 3, 3);
                g.drawLine(2, 9, 18, 9);
                g.drawLine(6, 2, 6, 5);
                g.drawLine(14, 2, 14, 5);
                g.drawLine(6, 13, 8, 13);
                g.drawLine(11, 13, 14, 13);
            }
            case "Queue" -> {
                g.drawLine(7, 5, 17, 5);
                g.drawLine(7, 10, 17, 10);
                g.drawLine(7, 15, 17, 15);
                g.drawLine(3, 5, 3, 5);
                g.drawLine(3, 10, 3, 10);
                g.drawLine(3, 15, 3, 15);
            }
            case "Schedule" -> {
                g.drawOval(2, 2, 16, 16);
                g.drawLine(10, 6, 10, 10);
                g.drawLine(10, 10, 13, 12);
            }
            case "Consultation" -> {
                g.drawRoundRect(4, 3, 12, 15, 3, 3);
                g.drawLine(7, 8, 13, 8);
                g.drawLine(7, 11, 13, 11);
                g.drawLine(7, 14, 10, 14);
            }
            case "Pharmacy" -> {
                g.rotate(-Math.PI / 4, 10, 10);
                g.drawRoundRect(1, 6, 18, 8, 8, 8);
                g.drawLine(10, 6, 10, 14);
                g.rotate(Math.PI / 4, 10, 10);
            }
            case "Billing" -> {
                g.drawRoundRect(2, 4, 16, 12, 3, 3);
                g.drawLine(2, 8, 18, 8);
                g.drawLine(5, 13, 9, 13);
            }
            case "Reports" -> {
                g.drawLine(3, 17, 17, 17);
                g.drawRect(4, 10, 3, 7);
                g.drawRect(9, 5, 3, 12);
                g.drawRect(14, 8, 3, 9);
            }
            case "Activity" -> {
                g.drawPolyline(new int[]{1, 6, 9, 13, 15, 19}, new int[]{10, 10, 3, 17, 10, 10}, 6);
            }
            default -> g.drawOval(4, 4, 12, 12);
        }
    }
}
