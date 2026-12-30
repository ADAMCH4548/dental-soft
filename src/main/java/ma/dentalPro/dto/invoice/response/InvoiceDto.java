package ma.dentalPro.dto.invoice.response;

import ma.dentalPro.domain.enums.InvoiceStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * An invoice as exposed to the UI. The author id is internal and left out.
 */
public record InvoiceDto(
        Long id,
        String number,
        Long consultationId,
        LocalDateTime invoiceDate,
        BigDecimal totalAmount,
        InvoiceStatus status,
        LocalDateTime validatedAt,
        List<InvoiceLineDto> lines
) {

    public InvoiceDto {
        lines = lines == null ? List.of() : List.copyOf(lines);
    }
}
