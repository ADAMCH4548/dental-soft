package ma.dentalPro.dto.invoice.mapper;

import ma.dentalPro.domain.invoice.Invoice;
import ma.dentalPro.domain.invoice.InvoiceLine;
import ma.dentalPro.dto.invoice.response.InvoiceDto;
import ma.dentalPro.dto.invoice.response.InvoiceLineDto;

import java.util.List;

/**
 * Converts invoice entities to DTOs. Static and stateless.
 */
public final class InvoiceDtoMapper {

    private InvoiceDtoMapper() {
    }

    public static InvoiceDto toDto(Invoice invoice) {
        if (invoice == null) {
            return null;
        }

        return new InvoiceDto(
                invoice.getId(),
                invoice.getNumber(),
                invoice.getConsultationId(),
                invoice.getInvoiceDate(),
                invoice.getTotalAmount(),
                invoice.getStatus(),
                invoice.getValidatedAt(),
                toLineDtos(invoice.getLines())
        );
    }

    public static InvoiceLineDto toDto(InvoiceLine line) {
        if (line == null) {
            return null;
        }

        return new InvoiceLineDto(
                line.getId(),
                line.getLabel(),
                line.getQuantity(),
                line.getUnitPrice(),
                line.getLineAmount()
        );
    }

    public static List<InvoiceDto> toDtos(List<Invoice> invoices) {
        if (invoices == null) {
            return List.of();
        }

        return invoices.stream().map(InvoiceDtoMapper::toDto).toList();
    }

    public static List<InvoiceLineDto> toLineDtos(List<InvoiceLine> lines) {
        if (lines == null) {
            return List.of();
        }

        return lines.stream().map(InvoiceDtoMapper::toDto).toList();
    }
}
