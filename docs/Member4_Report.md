# Member 4 — Pharmacy and billing

The pharmacy screen lists open prescriptions and medication stock. The pharmacist can dispense one or more lines, finish a partial prescription, reject an unfilled prescription with a reason, add medication and restock supplies. The billing screen lists invoices, shows line items and payment history, and supports service charges, discounts, full or partial payments and reporting by payment date. Both screens use the shared `gui.UIKit` and a resizable list-and-detail view.

## Exception handling

- Input forms validate whole quantities, decimal amounts and report dates before calling a service. Service errors are displayed with `UIKit.showError`.
- Pharmacy validates the prescription state, the remaining quantities, available inventory and the invoice's patient and visit before writing. It prepares changes on copies and saves stock and the updated prescription before adding all medication charges in one invoice save.
- If a write fails, the pharmacy service restores earlier successful writes in reverse order. If restoration also fails, the error asks the operator to check the records before retrying and keeps the rollback exception for diagnosis.
- Billing rejects nonpositive or excessive payments, references already used on any invoice and discounts that reduce the total below the amount paid. It saves an edited copy so a failed write leaves the previous invoice accessible.

## Design patterns

| Pattern | Implementation |
|---|---|
| Builder | `Invoice.Builder` constructs an invoice for a patient and visit. It collects the consultation and optional service items before validating and returning the invoice. |
| Strategy | `DiscountPolicy` provides interchangeable percentage, fixed and no-discount policies. The invoice computes its total through the active policy. |

## Verification

| Case | Result |
|---|---|
| Partial dispensing and final fulfillment | Remaining quantities and prescription status updated. Dispensing exactly the available inventory brought stock to zero. |
| Quantity above stock, quantity above prescription remainder, and zero quantity | Each operation was rejected. Stock stayed unchanged. |
| One patient with two visits | Medication appeared only on the invoice for the prescription's visit. |
| Failure writing the invoice during dispensing | Stock, prescription state and invoice total matched their original values after reopening the files. |
| Invalid payment, overpayment and repeated reference on a different invoice | Each operation was rejected. |
| Date-range reporting, partial and exact-balance payments | Reporting totaled the recorded payments for the selected dates, and invoice status moved from partial to paid. |
| Invalid percentage and fixed discount greater than the subtotal | Percentages outside 0–100 were rejected. The fixed discount reduced an unpaid invoice to zero without producing a negative balance. |
| Shared theme, panel navigation, search, filters, history and resizing | Both panels rendered with `UIKit` colors. Component checks passed, including resizing the split pane. |

The module compiled on Java 21. Screenshots use temporary demo records. The integrated application still needs the team entry point and the queue, appointment and doctor dependencies from their owners.

## Integration and local demo

The final application should construct `BillingPanel` with its `BillingService` and `PharmacyPanel` with a `PharmacyService` using that same billing service. Register the panels with the appropriate roles and call `refresh()` when each is shown. Create the invoice with the same `visitId` stored on the prescription so charges for repeat visits reach the correct invoice.

To run the standalone demo from the project directory in PowerShell with JDK 21:

```powershell
$member4Out = Join-Path $env:TEMP "smart-hospital-member4"
New-Item -ItemType Directory -Force $member4Out | Out-Null
javac -encoding UTF-8 -d $member4Out -sourcepath src src/gui/PharmacyBillingPreview.java
java -cp $member4Out gui.PharmacyBillingPreview
```

The preview stores sample data in a temporary directory. As a smoke test, dispense two units of Paracetamol from `RX-1031`, open invoice `V-1041`, and record a payment of 50 with a new reference. Its balance moves from 220.00 to 223.00 after dispensing, then to 173.00 after payment.

## Submission assets

- [Editable diagrams](uml/Member4_Diagrams.drawio) — dispensing sequence, class overview and bonus payment communication diagram.
- [Pharmacy](screenshoots/Member4-Pharmacy.png), [inventory](screenshoots/Member4-Inventory.png), and [billing](screenshoots/Member4-Billing.png) screenshots.
