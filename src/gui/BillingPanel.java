package gui;

import model.DiscountPolicy;
import model.Invoice;
import model.Payment;
import service.BillingService;
import validation.Validator;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static gui.PharmacyBillingUi.*;

public final class BillingPanel extends JPanel {
    private final BillingService service;
    private final JLabel invoiceCount = label("0", 26, true, INK);
    private final JLabel dueCount = label("0", 26, true, WARNING);
    private final JLabel outstanding = label("0.00", 26, true, PRIMARY);
    private final JLabel selected = label("Select an invoice", 17, true, INK);
    private final JLabel state = label(" ", 12, true, MUTED);
    private final JLabel cancellationReason = label(" ", 12, false, MUTED);
    private final JLabel totalValue = label("—", 16, true, INK);
    private final JLabel discountValue = label("—", 16, true, INK);
    private final JLabel paidValue = label("—", 16, true, INK);
    private final JLabel dueValue = label("Amount due", 16, true, LIGHT_INK);
    private final JLabel collection = label("—", 12, true, LIGHT_MUTED);
    private final JProgressBar paymentProgress = progress();
    private final JLabel feedback = label(" ", 12, true, PRIMARY);
    private final JTextField search = field(17);
    private final JCheckBox unpaidOnly = new JCheckBox("Unpaid only");
    private final JTable invoices = table("No matching invoices", "Invoice", "Patient", "Due", "Status");
    private final JTable items = table("No invoice items", "Description", "Qty", "Unit price", "Amount");
    private final JTable payments = table("No payments recorded", "Reference", "Date", "Method", "Amount");
    private final JButton add = button("Add service", false);
    private final JButton discount = button("Apply discount", false);
    private final JButton pay = button("Record payment", true);
    private final JButton cancel = button("Cancel invoice", false);
    private List<Invoice> data = List.of();

    public BillingPanel(BillingService service) {
        this.service = service;
        page(this);

        JPanel top = flat(new BorderLayout(0, 17));
        JButton report = button("Billing report", false);
        report.addActionListener(event -> runAction(this, this::report));
        top.add(header("Billing", "Track invoices, payments and outstanding balances.", report), BorderLayout.NORTH);
        top.add(overview(metric("Total invoices", invoiceCount, Glyph.INVOICE, false),
                metric("Invoices with a balance", dueCount, Glyph.ALERT, true),
                metric("Outstanding balance", outstanding, Glyph.WALLET, false)), BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);
        add(workspace(), BorderLayout.CENTER);
        add(feedback, BorderLayout.SOUTH);

        watch(search, this::renderInvoices);
        unpaidOnly.addActionListener(event -> renderInvoices());
        invoices.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) showInvoice();
        });
        add.addActionListener(event -> runAction(this, this::addService));
        discount.addActionListener(event -> runAction(this, this::discount));
        pay.addActionListener(event -> runAction(this, this::pay));
        cancel.addActionListener(event -> runAction(this, this::cancelInvoice));
        runAction(this, this::refresh);
    }

    private JPanel workspace() {
        JPanel list = flat(new BorderLayout(0, 10));
        JPanel filters = stack();
        filters.add(label("Invoices", 16, true, INK));
        filters.add(Box.createVerticalStrut(9));
        JLabel searchLabel = label("Search invoice or patient", 12, false, MUTED);
        searchLabel.setLabelFor(search);
        filters.add(searchLabel);
        filters.add(Box.createVerticalStrut(4));
        JPanel searchBox = new JPanel(new BorderLayout());
        searchBox.setOpaque(false);
        searchBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        searchBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, search.getPreferredSize().height));
        searchBox.add(search);
        filters.add(searchBox);
        unpaidOnly.setOpaque(false);
        unpaidOnly.setForeground(INK);
        filters.add(Box.createVerticalStrut(5));
        filters.add(unpaidOnly);
        list.add(filters, BorderLayout.NORTH);
        widths(invoices, 95, 85, 80, 108);
        invoices.getColumnModel().getColumn(0).setMinWidth(62);
        invoices.getColumnModel().getColumn(1).setMinWidth(76);
        invoices.getColumnModel().getColumn(2).setMinWidth(57);
        invoices.getColumnModel().getColumn(3).setMinWidth(110);
        list.add(scroll(invoices, 260), BorderLayout.CENTER);
        JPanel invoiceActions = flat(new FlowLayout(FlowLayout.LEADING, 0, 0));
        invoiceActions.add(cancel);
        list.add(invoiceActions, BorderLayout.SOUTH);

        JPanel detail = flat(new BorderLayout(0, 11));
        JPanel detailTop = stack();
        detailTop.add(selected);
        detailTop.add(Box.createVerticalStrut(5));
        detailTop.add(state);
        detailTop.add(cancellationReason);
        detailTop.add(Box.createVerticalStrut(8));
        JPanel amounts = facts();
        amounts.add(fact("Invoice total", totalValue));
        amounts.add(fact("Discount", discountValue));
        amounts.add(fact("Paid", paidValue));
        detailTop.add(amounts);
        detailTop.add(Box.createVerticalStrut(10));
        detailTop.add(activityBand(dueValue, collection, paymentProgress));
        detail.add(detailTop, BorderLayout.NORTH);

        JTabbedPane tabs = tabs();
        widths(items, 204, 60, 102, 102);
        widths(payments, 125, 105, 105, 92);
        tabs.addTab("Invoice items", scroll(items, 210));
        tabs.addTab("Payment history", scroll(payments, 210));
        detail.add(tabs, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        actions.setOpaque(false);
        actions.add(add);
        actions.add(discount);
        actions.add(pay);
        detail.add(actions, BorderLayout.SOUTH);

        return split(list, detail, 360);
    }

    public void refresh() {
        data = service.allInvoices();
        invoiceCount.setText(Integer.toString(data.size()));
        dueCount.setText(Long.toString(data.stream().filter(invoice -> invoice.remaining().signum() > 0).count()));
        BigDecimal total = data.stream().map(Invoice::remaining)
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
        outstanding.setText(total.toPlainString());
        renderInvoices();
    }

    private void renderInvoices() {
        String id = selectedId(invoices);
        rows(invoices, data.stream()
                .filter(invoice -> !unpaidOnly.isSelected() || invoice.remaining().signum() > 0)
                .map(invoice -> new Object[]{invoice.getId(), invoice.getPatientId(), invoice.remaining(), status(invoice)})
                .toArray(Object[][]::new));
        filter(invoices, search.getText(), 0, 1);
        select(invoices, id);
        showInvoice();
    }

    private Invoice selection() {
        String id = selectedId(invoices);
        return data.stream().filter(invoice -> invoice.getId().equals(id)).findFirst().orElse(null);
    }

    private void showInvoice() {
        Invoice invoice = selection();
        boolean activeInvoice = invoice != null && !invoice.isCancelled();
        add.setEnabled(activeInvoice);
        discount.setEnabled(activeInvoice);
        pay.setEnabled(activeInvoice && invoice.remaining().signum() > 0);
        cancel.setEnabled(invoice != null && invoice.canCancel());
        cancel.setToolTipText("Available for invoices with no recorded payments.");
        cancellationReason.setVisible(invoice != null && invoice.isCancelled());
        if (invoice == null) {
            selected.setText("Select an invoice");
            state.setText(" ");
            totalValue.setText("—");
            discountValue.setText("—");
            paidValue.setText("—");
            dueValue.setText("Amount due");
            collection.setText("—");
            paymentProgress.setValue(0);
            rows(items, new Object[0][]);
            rows(payments, new Object[0][]);
            return;
        }
        selected.setText("Invoice " + invoice.getId() + "   ·   Patient " + invoice.getPatientId());
        state.setText(status(invoice));
        state.setForeground(switch (invoice.getState()) {
            case PAID -> SUCCESS;
            case PARTIALLY_PAID -> WARNING;
            case UNPAID, CANCELLED -> DANGER;
        });
        if (invoice.isCancelled()) {
            String reason = "Reason: " + invoice.getCancellationReason() + " · " + invoice.getCancelledOn();
            cancellationReason.setText(reason);
            cancellationReason.setToolTipText(reason);
        }
        totalValue.setText(invoice.total().toPlainString());
        discountValue.setText(invoice.discount().toPlainString());
        paidValue.setText(invoice.paid().toPlainString());
        BigDecimal total = invoice.total();
        int collected = total.signum() == 0 ? 100 : invoice.paid().min(total)
                .multiply(BigDecimal.valueOf(100)).divide(total, 0, RoundingMode.HALF_UP).intValue();
        dueValue.setText("Amount due  " + invoice.remaining().toPlainString());
        collection.setText(invoice.isCancelled() ? "Cancelled"
                : total.signum() == 0 ? "No balance due" : collected + "% collected");
        paymentProgress.setValue(invoice.isCancelled() ? 0 : collected);
        rows(items, invoice.getItems().stream().map(item -> new Object[]{
                item.getDescription(), item.getQuantity(), item.getUnitPrice(), item.amount()
        }).toArray(Object[][]::new));
        rows(payments, invoice.getPayments().stream().map(payment -> new Object[]{
                payment.getReference(), payment.getDate(), payment.getMethod(), payment.getAmount()
        }).toArray(Object[][]::new));
    }

    private static String status(Invoice invoice) {
        return switch (invoice.getState()) {
            case UNPAID -> "Unpaid";
            case PARTIALLY_PAID -> "Partially paid";
            case PAID -> "Paid";
            case CANCELLED -> "Cancelled";
        };
    }

    private void cancelInvoice() {
        Invoice invoice = selection();
        if (invoice == null || !invoice.canCancel()) return;
        JTextField reason = field(28);
        if (!confirm(this, "Cancel invoice " + invoice.getId(), form("Reason", reason))) return;
        if (showValidation(this, Validator.required(reason.getText(), "Cancellation reason"))) return;
        String result = service.cancelInvoice(invoice.getId(), reason.getText());
        if (showValidation(this, result)) return;
        refresh();
        feedback.setText("Invoice " + invoice.getId() + " cancelled.");
    }

    private void pay() {
        Invoice invoice = selection();
        if (invoice == null) return;
        JTextField amount = field(18), reference = field(18);
        amount.setText(invoice.remaining().toPlainString());
        JComboBox<String> methods = new JComboBox<>(new String[]{"Cash", "Card", "Bank transfer"});
        UIKit.styleComboBox(methods);
        if (!confirm(this, "Record payment · " + invoice.getId(),
                form("Amount", amount, "Payment method", methods, "Reference", reference))) return;
        String error = Validator.firstError(Validator.required(reference.getText(), "Payment reference"),
                Validator.number(amount.getText(), "Amount"));
        if (showValidation(this, error)) return;
        BigDecimal value = new BigDecimal(amount.getText().trim());
        if (showValidation(this, Validator.positive(value, "Payment amount"))) return;
        String result = service.pay(invoice.getId(), reference.getText(), value,
                (String) methods.getSelectedItem(), LocalDate.now());
        if (showValidation(this, result)) return;
        Invoice updated = service.findById(invoice.getId());
        refresh();
        feedback.setText("Payment recorded. Remaining balance: " + updated.remaining());
    }

    private void addService() {
        Invoice invoice = selection();
        if (invoice == null) return;
        JTextField description = field(20), quantity = field(14), price = field(14);
        quantity.setText("1");
        if (!confirm(this, "Add service · " + invoice.getId(),
                form("Description", description, "Quantity", quantity, "Unit price", price))) return;
        String error = Validator.firstError(Validator.required(description.getText(), "Description"),
                Validator.wholeNumber(quantity.getText(), "Quantity"), Validator.number(price.getText(), "Unit price"));
        if (showValidation(this, error)) return;
        int count = Integer.parseInt(quantity.getText().trim());
        if (showValidation(this, Validator.positive(count, "Quantity"))) return;
        String result = service.addItem(invoice.getId(), description.getText(), count,
                new BigDecimal(price.getText().trim()));
        if (showValidation(this, result)) return;
        refresh();
        feedback.setText("Service added to invoice " + invoice.getId() + ".");
    }

    private void discount() {
        Invoice invoice = selection();
        if (invoice == null) return;
        JComboBox<String> types = new JComboBox<>(new String[]{"No discount", "Percentage", "Fixed amount"});
        UIKit.styleComboBox(types);
        JTextField value = field(16);
        if (invoice.getDiscountPolicy() instanceof DiscountPolicy.PercentDiscount percent) {
            types.setSelectedIndex(1);
            value.setText(percent.getPercentage().toPlainString());
        } else if (invoice.getDiscountPolicy() instanceof DiscountPolicy.FixedDiscount fixed) {
            types.setSelectedIndex(2);
            value.setText(fixed.getAmount().toPlainString());
        }
        value.setEnabled(types.getSelectedIndex() != 0);
        types.addActionListener(event -> value.setEnabled(types.getSelectedIndex() != 0));
        if (!confirm(this, "Apply discount · " + invoice.getId(), form("Discount type", types, "Value", value))) return;
        String result;
        int type = types.getSelectedIndex();
        if (type > 0) {
            if (showValidation(this, Validator.number(value.getText(), "Discount"))) return;
            BigDecimal amount = new BigDecimal(value.getText().trim());
            if (type == 1) {
                result = service.applyPercentageDiscount(invoice.getId(), amount);
            } else {
                result = service.applyFixedDiscount(invoice.getId(), amount);
            }
        } else {
            result = service.applyDiscount(invoice.getId(), new DiscountPolicy.NoDiscount());
        }
        if (showValidation(this, result)) return;
        Invoice updated = service.findById(invoice.getId());
        refresh();
        feedback.setText("Discount applied. Invoice total: " + updated.total());
    }

    private static LocalDate parseReportDate(String text) {
        String value = text.trim();
        if (!value.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) return null;
        int year = Integer.parseInt(value.substring(0, 4));
        int month = Integer.parseInt(value.substring(5, 7));
        int day = Integer.parseInt(value.substring(8, 10));
        if (month < 1 || month > 12 || day < 1 || day > YearMonth.of(year, month).lengthOfMonth()) {
            return null;
        }
        return LocalDate.of(year, month, day);
    }

    private void report() {
        JTextField from = field(13), to = field(13);
        LocalDate today = LocalDate.now();
        from.setText(today.withDayOfMonth(1).toString());
        to.setText(today.toString());
        if (!confirm(this, "Billing report",
                form("From (YYYY-MM-DD)", from, "To (YYYY-MM-DD)", to))) return;
        LocalDate start = parseReportDate(from.getText());
        LocalDate end = parseReportDate(to.getText());
        if (showValidation(this, start == null || end == null ? "Enter valid dates in YYYY-MM-DD format."
                : Validator.dateRange(start, end))) return;
        BigDecimal revenue = service.revenue(start, end);
        JTable entries = table("No payments in this period", "Invoice", "Date", "Reference", "Method", "Amount");
        rows(entries, service.allInvoices().stream()
                .flatMap(invoice -> invoice.getPayments().stream()
                        .filter(payment -> !payment.getDate().isBefore(start) && !payment.getDate().isAfter(end))
                        .map(payment -> new Object[]{invoice.getId(), payment.getDate(), payment.getReference(),
                                payment.getMethod(), payment.getAmount()}))
                .toArray(Object[][]::new));
        JPanel result = flat(new BorderLayout(0, 10));
        result.add(label("Payments received: " + revenue, 18, true, INK), BorderLayout.NORTH);
        JScrollPane list = scroll(entries, 235);
        list.setPreferredSize(new Dimension(600, 235));
        result.add(list, BorderLayout.CENTER);
        message(this, "Billing report · " + start + " to " + end, result);
    }
}
