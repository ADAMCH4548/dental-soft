package ma.dentalPro.domain.invoice;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;

/**
 * Money rules for invoices. All amounts are BigDecimal with scale 2
 * (DECIMAL(12,2) in the database); never use float or double for money.
 */
public final class InvoiceCalculator {

    private static final int SCALE = 2;

    private InvoiceCalculator() {
    }

    /** quantity x unit price, scale 2. Must equal invoice_line.line_amount. */
    public static BigDecimal lineAmount(int quantity, BigDecimal unitPrice) {
        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero.");
        }

        if (unitPrice == null || unitPrice.signum() < 0) {
            throw new IllegalArgumentException(
                    "Unit price must not be negative.");
        }

        return unitPrice
                .multiply(BigDecimal.valueOf(quantity))
                .setScale(SCALE, RoundingMode.HALF_UP);
    }

    /** Builds a snapshot line (not yet attached to an invoice). */
    public static InvoiceLine buildLine(
            Long consultationProcedureId,
            String label,
            int quantity,
            BigDecimal unitPrice
    ) {
        InvoiceLine line = new InvoiceLine();

        line.setConsultationProcedureId(consultationProcedureId);
        line.setLabel(label);
        line.setQuantity(quantity);
        line.setUnitPrice(unitPrice);
        line.setLineAmount(lineAmount(quantity, unitPrice));

        return line;
    }

    /** Sum of the line amounts, scale 2. An empty or null collection gives 0.00. */
    public static BigDecimal total(Collection<InvoiceLine> lines) {
        BigDecimal total = BigDecimal.ZERO.setScale(SCALE);

        if (lines == null) {
            return total;
        }

        for (InvoiceLine line : lines) {
            total = total.add(line.getLineAmount());
        }

        return total.setScale(SCALE, RoundingMode.HALF_UP);
    }
}
