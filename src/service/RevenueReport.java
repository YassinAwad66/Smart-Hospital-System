package service;

import exceptions.HospitalException;
import model.Invoice;
import model.Payment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;

import java.util.List;

public final class RevenueReport extends Report {
    private final BillingService billingService;
    private BigDecimal periodRevenue = BigDecimal.ZERO.setScale(2);

    public RevenueReport(BillingService billingService) {
        super(
                "Revenue Report",
                List.of("Invoice ID", "Patient ID", "Payment Reference",
                        "Date", "Method", "Amount"));

        if (billingService == null) {
            throw new HospitalException("Billing service is required.");
        }

        this.billingService = billingService;
    }

    @Override
    protected List<List<String>> loadRows(LocalDate from, LocalDate to) {

        List<List<String>> rows = new ArrayList<>();
        periodRevenue = BigDecimal.ZERO.setScale(2);

        // Go through all invoices.
        for (Invoice invoice : billingService.allInvoices()) {

            // Go through the payments of each invoice.
            for (Payment payment : invoice.getPayments()) {

                LocalDate date = payment.getDate();

                // Include payments within the selected dates.
                if (!date.isBefore(from) && !date.isAfter(to)) {

                    rows.add(List.of(
                            invoice.getId(),
                            invoice.getPatientId(),
                            payment.getReference(),
                            date.toString(),
                            payment.getMethod(),
                            payment.getAmount().toPlainString()));

                    // Add the payment to the total revenue.
                    periodRevenue = periodRevenue.add(payment.getAmount());
                }
            }
        }

        // Sort the rows by payment date.
        rows.sort((a, b) -> a.get(3).compareTo(b.get(3)));

        return rows;
    }

    @Override
    protected String buildSummary(List<List<String>> rows) {
        return "Payments: " + rows.size()
                + " | Revenue received: " + periodRevenue.toPlainString();
    }

}