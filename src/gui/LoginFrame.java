package gui;

import javax.swing.*;
import java.awt.*;
import java.util.Arrays;
import java.util.function.Consumer;
import model.User;
import service.AdminService;
import exceptions.HospitalException;

public class LoginFrame extends JFrame {
    private final AdminService adminService;
    private final Consumer<User> onLogin;
    private final JTextField usernameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final JLabel errorLabel = new JLabel(" ");

    public LoginFrame(AdminService adminService, Consumer<User> onLogin) {
        this.adminService = adminService;
        this.onLogin = onLogin;
        setTitle("Smart Hospital - Login");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        JPanel panel = UIKit.createCard(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1;
        c.insets = new Insets(7, 20, 7, 20);
        JLabel title = new JLabel(adminService.loadSettings().getProperty("hospitalName"));
        UIKit.styleTitle(title);
        JLabel subtitle = new JLabel("Sign in");
        UIKit.styleHeading(subtitle);
        JLabel username = new JLabel("Username"); UIKit.styleLabel(username);
        JLabel password = new JLabel("Password"); UIKit.styleLabel(password);
        UIKit.styleTextField(usernameField);
        UIKit.stylePasswordField(passwordField);
        JButton login = new JButton("Login");
        UIKit.stylePrimaryButton(login);
        errorLabel.setForeground(UIKit.WARNING_COLOR);
        for (Component component : new Component[]{title, subtitle, username, usernameField,
                password, passwordField, login, errorLabel}) {
            c.gridy++;
            panel.add(component, c);
        }
        add(panel);
        getRootPane().setDefaultButton(login);
        login.addActionListener(e -> handleLogin());
        setSize(500, 460);
        setLocationRelativeTo(null);
    }

    private void handleLogin() {
        errorLabel.setText(" ");
        char[] chars = passwordField.getPassword();
        try {
            User user = adminService.login(usernameField.getText(), new String(chars));
            onLogin.accept(user);
            dispose();
        } catch (HospitalException e) {
            adminService.logout();
            errorLabel.setText(e.getMessage());
        } finally {
            Arrays.fill(chars, '\0');
            passwordField.setText("");
        }
    }
}
