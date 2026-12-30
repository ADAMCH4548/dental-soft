package ma.dentalPro.dto.invoice.response;

import java.math.BigDecimal;

/**
 * One invoice line as exposed to the UI.
 * Internal ids (invoice, consultation procedure) are left out.
 */
public record InvoiceLineDto(
        Long id,
        String label,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal lineAmount
) {
}
