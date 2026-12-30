package ma.dentalPro.ui.modules.invoice.controller.api;

import ma.dentalPro.dto.invoice.response.InvoiceDto;
import ma.dentalPro.dto.invoice.response.InvoiceLineDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;

import java.time.LocalDate;
import java.util.List;

/**
 * Operations the UI can use on invoices. Every call receives the connected
 * user and fails with InvoiceAccessDeniedException if that user lacks the
 * required privilege (INVOICE_READ, INVOICE_CREATE or INVOICE_VALIDATE).
 */
public interface InvoiceController {

    /** The connected user becomes the author of the invoice. */
    InvoiceDto createFromConsultation(Long consultationId, UserPrincipal principal);

    InvoiceDto findById(Long invoiceId, UserPrincipal principal);

    InvoiceDto findByNumber(String number, UserPrincipal principal);

    InvoiceDto findByConsultationId(Long consultationId, UserPrincipal principal);

    List<InvoiceDto> findAll(UserPrincipal principal);

    List<InvoiceDto> findByPatientId(Long patientId, UserPrincipal principal);

    List<InvoiceDto> findByDateRange(LocalDate start, LocalDate end, UserPrincipal principal);

    List<InvoiceLineDto> getLines(Long invoiceId, UserPrincipal principal);

    InvoiceDto validate(Long invoiceId, UserPrincipal principal);

    void exportPdf(Long invoiceId, java.nio.file.Path outputPath, UserPrincipal principal);
}
