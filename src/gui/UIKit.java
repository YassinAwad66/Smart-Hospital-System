
package gui;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.JTableHeader;

public final class UIKit {

    private UIKit() {
        // Prevent object creation
    }

    // =====================================
    // 1. COLOR PALETTE
    // =====================================

    public static final Color BACKGROUND_COLOR =
            new Color(16, 27, 51); //dark blue
    // for elements like panels, cards, and text fields
    public static final Color SURFACE_COLOR =
            new Color(24, 40, 68);//slightly lighter dark blue
    //for important buttons, highlights, and accents
    public static final Color PRIMARY_COLOR =
            new Color(37, 99, 235); //blue

    public static final Color PRIMARY_HOVER =
            new Color(29, 78, 216); //slightly darker blue for hover effect

    public static final Color ACCENT_COLOR =
            new Color(96, 165, 250);//lighter blue for accents and highlights

    public static final Color TEXT_COLOR =
            new Color(241, 245, 249);//off-white for text

    public static final Color SECONDARY_TEXT =
            new Color(148, 163, 184);//grayish-blue for secondary text

    public static final Color BORDER_COLOR =
            new Color(51, 65, 85);//dark gray-blue for borders and dividers
    // for JOPtionPane 
    public static final Color SUCCESS_COLOR =
            new Color(34, 197, 94);//green for success messages

    public static final Color ERROR_COLOR =
            new Color(239, 68, 68);//red for error messages

    public static final Color WARNING_COLOR =
            new Color(245, 158, 11);//yellow for warning messages


    // =====================================
    // 2. FONTS
    // =====================================

    public static final Font TITLE_FONT =
            new Font("Segoe UI", Font.BOLD, 24);

    public static final Font HEADING_FONT =
            new Font("Segoe UI", Font.BOLD, 18);

    public static final Font BODY_FONT =
            new Font("Segoe UI", Font.PLAIN, 14);

    public static final Font SMALL_FONT =
            new Font("Segoe UI", Font.PLAIN, 12);

    public static final Font BUTTON_FONT =
            new Font("Segoe UI", Font.BOLD, 14);


    // =====================================
    // 3. BUTTON STYLING
    // =====================================

    // for important actions like submitting forms or confirming actions
    public static void stylePrimaryButton(JButton button) {

        button.setFont(BUTTON_FONT);
        button.setForeground(TEXT_COLOR);
        button.setBackground(PRIMARY_COLOR);

        button.setFocusPainted(false);
        button.setOpaque(true); 
        button.setContentAreaFilled(true);

        button.setBorder(
                new EmptyBorder(10, 20, 10, 20)
        );//for text padding inside the button

        button.setCursor(
                new Cursor(Cursor.HAND_CURSOR)
        );

        button.addMouseListener(new MouseAdapter() {

            @Override
            public void mouseEntered(MouseEvent e) {
                button.setBackground(PRIMARY_HOVER);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                button.setBackground(PRIMARY_COLOR);
            }
        });
    }


    public static void styleSecondaryButton(JButton button) {

        button.setFont(BUTTON_FONT);
        button.setForeground(TEXT_COLOR);
        button.setBackground(SURFACE_COLOR);

        button.setFocusPainted(false);
        button.setOpaque(true);

        button.setBorder(
                BorderFactory.createCompoundBorder(
                        new LineBorder(BORDER_COLOR),
                        new EmptyBorder(9, 18, 9, 18)
                )
        );

        button.setCursor(
                new Cursor(Cursor.HAND_CURSOR)
        );
    }

    // for actions that indicate errors or destructive actions like deletions !!!
    public static void styleDangerButton(JButton button) {

        button.setFont(BUTTON_FONT);
        button.setForeground(TEXT_COLOR);
        button.setBackground(ERROR_COLOR);

        button.setFocusPainted(false);
        button.setOpaque(true);

        button.setBorder(
                new EmptyBorder(10, 20, 10, 20)
        );

        button.setCursor(
                new Cursor(Cursor.HAND_CURSOR)
        );
    }


    // =====================================
    // 4. TEXT FIELD STYLING
    // =====================================

    public static void styleTextField(JTextField field) {

        field.setFont(BODY_FONT);
        field.setForeground(TEXT_COLOR);
        field.setBackground(SURFACE_COLOR);
        field.setCaretColor(ACCENT_COLOR);

        field.setBorder(
                BorderFactory.createCompoundBorder(
                        new LineBorder(BORDER_COLOR, 1),
                        new EmptyBorder(8, 10, 8, 10)
                )
        );
    }


    public static void stylePasswordField(
            JPasswordField field) {

        field.setFont(BODY_FONT);
        field.setForeground(TEXT_COLOR);
        field.setBackground(SURFACE_COLOR);
        field.setCaretColor(ACCENT_COLOR);
        
        field.setBorder(
                BorderFactory.createCompoundBorder(
                        new LineBorder(BORDER_COLOR, 1),
                        new EmptyBorder(8, 10, 8, 10)
                )
        );
    }


    // =====================================
    // 5. LABEL STYLING
    // =====================================

    //for Dashboard ,Patientmanagements and Reports
    public static void styleTitle(JLabel label) {
        label.setFont(TITLE_FONT);
        label.setForeground(TEXT_COLOR);
    }

    //for Patient Info ,personal Details and Appointments
    public static void styleHeading(JLabel label) {
        label.setFont(HEADING_FONT);
        label.setForeground(TEXT_COLOR);
    }

    //for general text and descriptions
    public static void styleLabel(JLabel label) {
        label.setFont(BODY_FONT);
        label.setForeground(TEXT_COLOR);
    }

    //for less important text or secondary information
    public static void styleSecondaryLabel(JLabel label) {
        label.setFont(SMALL_FONT);
        label.setForeground(SECONDARY_TEXT);
    }


    // =====================================
    // 6. PANEL STYLING
    // =====================================

    
    public static void stylePanel(JPanel panel) {

        panel.setBackground(BACKGROUND_COLOR);
    }


    
    public static void styleCard(JPanel panel) {

        panel.setBackground(SURFACE_COLOR);

        panel.setBorder(
                BorderFactory.createCompoundBorder(
                        new LineBorder(BORDER_COLOR, 1),
                        new EmptyBorder(15, 15, 15, 15)
                )
        );
    }


    // =====================================
    // 7. COMBO BOX STYLING
    // =====================================

    public static void styleComboBox(
            JComboBox<?> comboBox) {

        comboBox.setFont(BODY_FONT);
        comboBox.setForeground(TEXT_COLOR);
        comboBox.setBackground(SURFACE_COLOR);

        comboBox.setBorder(
                new LineBorder(BORDER_COLOR)
        );
    }


    // =====================================
    // 8. TABLE STYLING
    // =====================================

    public static void styleTable(JTable table) {

        table.setFont(BODY_FONT);
        table.setForeground(TEXT_COLOR);
        table.setBackground(SURFACE_COLOR);

        table.setSelectionBackground(PRIMARY_COLOR);
        table.setSelectionForeground(Color.WHITE);

        table.setRowHeight(35);
        table.setGridColor(BORDER_COLOR);

        table.setShowGrid(true);
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();

        header.setFont(BUTTON_FONT);
        header.setForeground(TEXT_COLOR);
        header.setBackground(BACKGROUND_COLOR);

        header.setPreferredSize(
                new Dimension(0, 40)
        );
    }


    // =====================================
    // 9. CUSTOM DIALOGS
    // =====================================

    private static void showMessage(
            Component parent,
            String title,
            String message,
            Color accentColor) {

        Window owner =
                SwingUtilities.getWindowAncestor(parent);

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
                + message +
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

        dialog.setSize(400, 210);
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


    // =====================================
    // 10. CONFIRMATION DIALOG
    // =====================================

    public static boolean showConfirm(
            Component parent,
            String message) {

        Window owner =
                SwingUtilities.getWindowAncestor(parent);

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
        panel.setBorder(
                new EmptyBorder(25, 25, 25, 25)
        );

        JLabel label = new JLabel(
                "<html><div style='width:300px;'>"
                + message +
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
        dialog.setSize(420, 190);
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);

        return confirmed[0];
    }

}
