package gui;

import exceptions.HospitalException;
import model.User;
import service.AdminService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Path2D;
import java.util.Arrays;
import java.util.function.Consumer;

public class LoginFrame extends JFrame {
    private final AdminService adminService;
    private final Consumer<User> onLogin;
    private final JTextField usernameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final JLabel errorLabel = new JLabel(" ");
    private final JPanel errorBanner = new JPanel(new BorderLayout(8, 0));

    public LoginFrame(AdminService adminService, Consumer<User> onLogin) {
        this.adminService = adminService;
        this.onLogin = onLogin;
        String hospitalName = adminService.loadSettings().getProperty("hospitalName", "Smart Hospital");
        setTitle(hospitalName + " — Sign In");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel shell = new JPanel(new GridLayout(1, 2));
        shell.setBackground(UIKit.BACKGROUND_COLOR);
        shell.add(buildHeroPanel(hospitalName));
        shell.add(buildFormPanel(hospitalName));

        setContentPane(shell);
        setSize(880, 520);
        setMinimumSize(new Dimension(760, 470));
        setResizable(false);
        setLocationRelativeTo(null);
        SwingUtilities.invokeLater(usernameField::requestFocusInWindow);
    }

    private JPanel buildHeroPanel(String hospitalName) {
        JPanel hero = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth(), h = getHeight();

                g2.setPaint(new LinearGradientPaint(0, 0, w, h,
                        new float[]{0f, 0.6f, 1f},
                        new Color[]{new Color(0x0B1528), new Color(0x112A4C), new Color(0x0F3A63)}));
                g2.fillRect(0, 0, w, h);

                // Soft decorative glow circles
                g2.setColor(new Color(56, 189, 248, 24));
                g2.fillOval(w - 190, -70, 280, 280);
                g2.setColor(new Color(37, 99, 235, 32));
                g2.fillOval(-80, h - 180, 260, 260);

                // Subtle medical grid dots
                g2.setColor(new Color(148, 163, 184, 18));
                for (int x = 28; x < w; x += 28) {
                    for (int y = 28; y < h; y += 28) {
                        g2.fillOval(x, y, 2, 2);
                    }
                }

                // Subtle ECG pulse line along the lower half
                g2.setColor(new Color(56, 189, 248, 85));
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int py = h - 108;
                Path2D ecg = new Path2D.Double();
                ecg.moveTo(0, py);
                ecg.lineTo(w * 0.22, py);
                ecg.lineTo(w * 0.26, py - 12);
                ecg.lineTo(w * 0.30, py + 8);
                ecg.lineTo(w * 0.34, py - 38);
                ecg.lineTo(w * 0.38, py + 26);
                ecg.lineTo(w * 0.42, py);
                ecg.lineTo(w * 0.50, py);
                ecg.lineTo(w * 0.54, py - 10);
                ecg.lineTo(w * 0.58, py);
                ecg.lineTo(w, py);
                g2.draw(ecg);

                g2.setColor(UIKit.BORDER_COLOR);
                g2.drawLine(w - 1, 0, w - 1, h);
                g2.dispose();
            }
        };
        hero.setBorder(new EmptyBorder(44, 42, 40, 42));

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        JComponent logo = UIKit.createIconBadge(UIKit.Glyph.CROSS, Color.WHITE, UIKit.PRIMARY_COLOR, 56);
        logo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel name = new JLabel(hospitalName);
        name.setFont(UIKit.font(28, true));
        name.setForeground(Color.WHITE);
        name.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel tagline = new JLabel("<html><div style='width:290px;'>Integrated clinical operations for appointments, patient queues, consultations, pharmacy, and billing.</div></html>");
        tagline.setFont(UIKit.font(14, false));
        tagline.setForeground(new Color(0xCBD5E1));
        tagline.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel pills = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        pills.setOpaque(false);
        pills.setAlignmentX(Component.LEFT_ALIGNMENT);
        pills.setMaximumSize(new Dimension(360, 90));
        for (String feat : new String[]{"Appointments", "Live Queue", "Pharmacy", "Billing"}) {
            pills.add(UIKit.createBadge(feat, UIKit.ACCENT_COLOR, new Color(56, 189, 248, 30)));
        }

        center.add(logo);
        center.add(Box.createVerticalStrut(22));
        center.add(name);
        center.add(Box.createVerticalStrut(12));
        center.add(tagline);
        center.add(Box.createVerticalStrut(24));
        center.add(pills);

        JLabel foot = new JLabel("Secure Staff Portal  •  Role-Based Access");
        foot.setFont(UIKit.font(12, false));
        foot.setForeground(new Color(0x94A3B8));

        hero.add(center, BorderLayout.CENTER);
        hero.add(foot, BorderLayout.SOUTH);
        return hero;
    }

    private JPanel buildFormPanel(String hospitalName) {
        JPanel outer = UIKit.createGradientPanel();
        outer.setLayout(new GridBagLayout());
        outer.setBorder(new EmptyBorder(40, 46, 40, 46));

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Welcome back");
        title.setFont(UIKit.font(26, true));
        title.setForeground(UIKit.TEXT_COLOR);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = new JLabel("Sign in with your staff account to continue.");
        sub.setFont(UIKit.BODY_FONT);
        sub.setForeground(UIKit.SECONDARY_TEXT);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel userLabel = new JLabel("Username");
        userLabel.setFont(UIKit.font(12, true));
        userLabel.setForeground(UIKit.SECONDARY_TEXT);
        userLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        UIKit.styleTextField(usernameField);
        usernameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        usernameField.setPreferredSize(new Dimension(320, 44));
        usernameField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel passLabel = new JLabel("Password");
        passLabel.setFont(UIKit.font(12, true));
        passLabel.setForeground(UIKit.SECONDARY_TEXT);
        passLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        UIKit.stylePasswordField(passwordField);
        passwordField.setBorder(new EmptyBorder(8, 12, 8, 6));
        char defaultEcho = passwordField.getEchoChar();

        JButton togglePass = new JButton("Show");
        UIKit.styleGhostButton(togglePass);
        togglePass.setFont(UIKit.font(11, true));
        togglePass.setBorder(new EmptyBorder(4, 10, 4, 10));
        togglePass.addActionListener(e -> {
            boolean hidden = passwordField.getEchoChar() != 0;
            passwordField.setEchoChar(hidden ? (char) 0 : defaultEcho);
            togglePass.setText(hidden ? "Hide" : "Show");
        });

        JPanel passWrap = new JPanel(new BorderLayout());
        passWrap.setBackground(new Color(0x111C2F));
        passWrap.setBorder(BorderFactory.createLineBorder(UIKit.BORDER_COLOR, 1, true));
        passWrap.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        passWrap.setPreferredSize(new Dimension(320, 44));
        passWrap.setAlignmentX(Component.LEFT_ALIGNMENT);
        passWrap.add(passwordField, BorderLayout.CENTER);
        passWrap.add(togglePass, BorderLayout.EAST);
        passwordField.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) {
                passWrap.setBorder(BorderFactory.createLineBorder(UIKit.ACCENT_COLOR, 1, true));
            }
            @Override public void focusLost(java.awt.event.FocusEvent e) {
                passWrap.setBorder(BorderFactory.createLineBorder(UIKit.BORDER_COLOR, 1, true));
            }
        });

        errorBanner.setOpaque(true);
        errorBanner.setBackground(new Color(239, 68, 68, 32));
        errorBanner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(248, 113, 113, 110), 1, true),
                new EmptyBorder(8, 12, 8, 12)));
        errorBanner.setAlignmentX(Component.LEFT_ALIGNMENT);
        errorBanner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        errorBanner.setVisible(false);
        errorLabel.setFont(UIKit.font(12, true));
        errorLabel.setForeground(UIKit.ERROR_COLOR);
        errorBanner.add(new JLabel(UIKit.createGlyphIcon(UIKit.Glyph.ALERT, UIKit.ERROR_COLOR, 16)), BorderLayout.WEST);
        errorBanner.add(errorLabel, BorderLayout.CENTER);

        JButton login = new JButton("Sign In");
        UIKit.stylePrimaryButton(login);
        login.setFont(UIKit.font(14, true));
        login.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        login.setPreferredSize(new Dimension(320, 46));
        login.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel hint = new JLabel("Need access? Contact your hospital administrator.");
        hint.setFont(UIKit.font(11, false));
        hint.setForeground(UIKit.MUTED_TEXT);
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);

        form.add(title);
        form.add(Box.createVerticalStrut(6));
        form.add(sub);
        form.add(Box.createVerticalStrut(26));
        form.add(userLabel);
        form.add(Box.createVerticalStrut(6));
        form.add(usernameField);
        form.add(Box.createVerticalStrut(16));
        form.add(passLabel);
        form.add(Box.createVerticalStrut(6));
        form.add(passWrap);
        form.add(Box.createVerticalStrut(14));
        form.add(errorBanner);
        form.add(Box.createVerticalStrut(14));
        form.add(login);
        form.add(Box.createVerticalStrut(18));
        form.add(hint);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        outer.add(form, gbc);

        getRootPane().setDefaultButton(login);
        login.addActionListener(e -> handleLogin());
        return outer;
    }

    private void handleLogin() {
        errorBanner.setVisible(false);
        errorLabel.setText(" ");
        char[] chars = passwordField.getPassword();
        try {
            User user = adminService.login(usernameField.getText(), new String(chars));
            onLogin.accept(user);
            dispose();
        } catch (HospitalException e) {
            adminService.logout();
            errorLabel.setText(e.getMessage());
            errorBanner.setVisible(true);
            revalidate();
        } finally {
            Arrays.fill(chars, '\0');
            passwordField.setText("");
        }
    }
}
