package gui;

import data.RepositoryFactory;
import exceptions.HospitalException;
import model.Invoice;
import model.InvoiceItem;
import model.Medication;
import model.Payment;
import model.Prescription;
import model.PrescriptionItem;
import service.BillingService;
import service.PharmacyService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static gui.PharmacyBillingUi.*;

public final class PharmacyBillingPreview {
    private static final Path DATA_DIRECTORY = Path.of("database", "pharmacy-preview");

    private PharmacyBillingPreview() {}

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                JPanel workspace = createWorkspace();
                JFrame frame = new JFrame("Smart Hospital | Pharmacy & Billing Preview");
                frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
                frame.setContentPane(workspace);
                frame.setMinimumSize(new Dimension(1050, 650));
                frame.setSize(1270, 780);
                frame.setLocationRelativeTo(null);
                frame.setVisible(true);
            } catch (IOException | HospitalException error) {
                JOptionPane.showMessageDialog(null, error.getMessage(), "Preview data unavailable",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    static JPanel createWorkspace() throws IOException {
        initializeData();
        PreviewServices services = openServices(DATA_DIRECTORY);
        BillingService billing = services.billing();
        PharmacyService pharmacy = services.pharmacy();

        JPanel root = new JPanel(new BorderLayout());
        JPanel navigation = stack();
        navigation.setOpaque(true);
        navigation.setBackground(NAVY);
        navigation.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, NAVY), new EmptyBorder(25, 17, 21, 17)));
        navigation.setPreferredSize(new Dimension(205, 0));
        JPanel brand = new JPanel(new BorderLayout(9, 0));
        brand.setOpaque(false);
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel brandIcon = new JPanel(new GridBagLayout());
        brandIcon.setOpaque(false);
        brandIcon.add(iconBadge(Glyph.CROSS, Color.WHITE, PRIMARY, 34));
        brand.add(brandIcon, BorderLayout.LINE_START);
        JPanel brandText = stack();
        brandText.add(label("Smart Hospital", 16, true, LIGHT_INK));
        brandText.add(label("Staff workspace", 11, false, LIGHT_MUTED));
        brand.add(brandText, BorderLayout.CENTER);
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, brand.getPreferredSize().height));
        navigation.add(brand);
        navigation.add(Box.createVerticalStrut(31));
        JToggleButton pharmacyTab = navigationButton("Pharmacy", Glyph.CAPSULE);
        JToggleButton billingTab = navigationButton("Billing", Glyph.INVOICE);
        ButtonGroup group = new ButtonGroup();
        group.add(pharmacyTab);
        group.add(billingTab);
        navigation.add(pharmacyTab);
        navigation.add(Box.createVerticalStrut(7));
        navigation.add(billingTab);
        navigation.add(Box.createVerticalGlue());
        navigation.add(label("Saved demo data", 12, false, LIGHT_MUTED));
        root.add(navigation, BorderLayout.WEST);

        CardLayout layout = new CardLayout();
        JPanel content = new JPanel(layout);
        PharmacyPanel pharmacyPanel = new PharmacyPanel(pharmacy);
        BillingPanel billingPanel = new BillingPanel(billing);
        content.add(pharmacyPanel, "Pharmacy");
        content.add(billingPanel, "Billing");
        pharmacyTab.addActionListener(event -> runAction(root, () -> {
            pharmacyPanel.refresh();
            layout.show(content, "Pharmacy");
        }));
        billingTab.addActionListener(event -> runAction(root, () -> {
            billingPanel.refresh();
            layout.show(content, "Billing");
        }));
        pharmacyTab.setSelected(true);
        root.add(content, BorderLayout.CENTER);
        return root;
    }

    private static JToggleButton navigationButton(String text, Glyph glyph) {
        JToggleButton button = new JToggleButton(text) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D paint = (Graphics2D) graphics.create();
                paint.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (isSelected() || getModel().isRollover()) {
                    paint.setColor(isSelected() ? NAV_SELECTED : NAV_HOVER);
                    paint.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                }
                if (isSelected()) {
                    paint.setColor(LIGHT_ACCENT);
                    paint.fillRoundRect(0, 10, 3, getHeight() - 20, 3, 3);
                }
                if (hasFocus()) {
                    paint.setColor(PRIMARY);
                    paint.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                }
                paint.dispose();
                super.paintComponent(graphics);
            }
        };
        JComponent marker = iconBadge(glyph, LIGHT_ACCENT, new Color(0, 0, 0, 0), 24);
        marker.setSize(24, 24);
        button.setIcon(new Icon() {
            @Override public int getIconWidth() { return 24; }
            @Override public int getIconHeight() { return 24; }
            @Override public void paintIcon(Component component, Graphics graphics, int x, int y) {
                Graphics copy = graphics.create(x, y, 24, 24);
                marker.paint(copy);
                copy.dispose();
            }
        });
        button.setIconTextGap(8);
        button.setFont(font(14, true));
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        button.setPreferredSize(new Dimension(162, 42));
        button.setBorder(new EmptyBorder(10, 12, 10, 12));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.addItemListener(event -> button.setForeground(button.isSelected() ? Color.WHITE : LIGHT_MUTED));
        button.setForeground(LIGHT_MUTED);
        return button;
    }

    private static PreviewServices openServices(Path directory) {
        BillingService billing = new BillingService(
                RepositoryFactory.invoices(directory.resolve("invoices.csv")));
        PharmacyService pharmacy = new PharmacyService(
                RepositoryFactory.medications(directory.resolve("stock.csv")),
                RepositoryFactory.prescriptions(directory.resolve("prescriptions.csv")), billing);
        return new PreviewServices(billing, pharmacy);
    }

    private static void initializeData() throws IOException {
        if (Files.isDirectory(DATA_DIRECTORY)) return;

        Path parent = Files.createDirectories(DATA_DIRECTORY.getParent());
        Path staging = Files.createTempDirectory(parent, ".pharmacy-preview-");
        boolean installed = false;
        try {
            PreviewServices services = openServices(staging);
            seed(services.billing(), services.pharmacy());
            try {
                Files.move(staging, DATA_DIRECTORY);
                installed = true;
            } catch (FileAlreadyExistsException otherInstanceInitialized) {
                if (!Files.isDirectory(DATA_DIRECTORY)) throw otherInstanceInitialized;
            }
        } finally {
            if (!installed) {
                try (var paths = Files.walk(staging)) {
                    for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                        Files.delete(path);
                    }
                }
            }
        }
    }

    private record PreviewServices(BillingService billing, PharmacyService pharmacy) {}

    private static void seed(BillingService billing, PharmacyService pharmacy) {
        LocalDate today = LocalDate.now();
        checkDemoSave(pharmacy.addMedication(new Medication("MED-101", "Paracetamol", "Pain relief", 64, 15, money("1.50"))));
        checkDemoSave(pharmacy.addMedication(new Medication("MED-208", "Cetirizine", "Allergy", 6, 10, money("2.25"))));
        checkDemoSave(pharmacy.addMedication(new Medication("MED-310", "Oral Rehydration Salts", "Hydration", 38, 12, money("3.50"))));
        checkDemoSave(pharmacy.addMedication(new Medication("MED-412", "Saline Nasal Spray", "Respiratory", 0, 8, money("24.00"))));
        checkDemoSave(pharmacy.addMedication(new Medication("MED-530", "Vitamin D", "Supplements", 26, 8, money("4.75"))));

        billing.createInvoice("V-1041", "PT-1204", money("250"), List.of(
                new InvoiceItem("Laboratory screening", 1, money("120"))));
        billing.createInvoice("V-1042", "PT-1218", money("220"), List.of());
        billing.createInvoice("V-1043", "PT-1240", money("180"), List.of());
        billing.createInvoice("V-1044", "PT-1245", money("240"), List.of());
        checkDemoSave(billing.pay("V-1041", new Payment("PAY-3041", money("150"), "Cash", today)));
        checkDemoSave(billing.pay("V-1043", new Payment("PAY-3042", money("180"), "Card", today)));

        pharmacy.submit(new Prescription("RX-1031", "PT-1204", "DR-014", List.of(
                new PrescriptionItem("MED-101", 12, "As prescribed", "Per order", "3 days", ""),
                new PrescriptionItem("MED-310", 4, "As prescribed", "Per order", "2 days", "")), today, "V-1041"));
        pharmacy.submit(new Prescription("RX-1032", "PT-1218", "DR-008", List.of(
                new PrescriptionItem("MED-208", 6, "As prescribed", "Per order", "3 days", "")), today, "V-1042"));
        pharmacy.submit(new Prescription("RX-1033", "PT-1245", "DR-011", List.of(
                new PrescriptionItem("MED-530", 10, "As prescribed", "Per order", "5 days", "")), today, "V-1044"));
        checkDemoSave(pharmacy.dispense("RX-1032", Map.of(0, 2)));
    }

    private static void checkDemoSave(String error) {
        if (error != null) throw new IllegalStateException(error);
    }

    private static BigDecimal money(String value) {
        return new BigDecimal(value);
    }
}


