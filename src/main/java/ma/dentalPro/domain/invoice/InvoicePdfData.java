package ma.dentalPro.domain.invoice;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Everything printed on an invoice, except the clinic header (configuration). */
public record InvoicePdfData(
        String invoiceNumber,
        LocalDate issueDate,
        boolean draft,
        String patientName,
        String patientAddress,
        List<InvoiceLine> items,
        BigDecimal total,
        String currency
) {}
