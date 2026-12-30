package ma.dentalPro.service.invoice.api;

import ma.dentalPro.dto.invoice.response.InvoiceDto;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

/**
 * Invoice use cases. Invalid arguments throw IllegalArgumentException; every
 * other failure throws a subtype of InvoiceException (itself a ServiceException).
 */
public interface InvoiceService {

    /**
     * Generates a DRAFT invoice from a VALIDATED consultation, copying every
     * procedure into an invoice line, in one transaction.
     *
     * @param authorId id of the connected user creating the invoice
     */
    InvoiceDto createFromConsultation(Long consultationId, Long authorId);

    InvoiceDto findById(Long id);

    InvoiceDto findByNumber(String number);

    InvoiceDto findByConsultationId(Long consultationId);

    /** Newest first. */
    List<InvoiceDto> findAll();

    /** Newest first. */
    List<InvoiceDto> findByPatientId(Long patientId);

    /** Both dates inclusive. Newest first. */
    List<InvoiceDto> findByDateRange(LocalDate start, LocalDate end);

    /** DRAFT -> VALIDATED. A validated invoice can never change again. */
    InvoiceDto validate(Long invoiceId);

    // export invoice as PDF
    void exportInvoice(Long invoiceId, Path outputPath);
}
