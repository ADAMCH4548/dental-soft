package ma.dentalPro.ui.modules.invoice.controller.impl;

import ma.dentalPro.dto.invoice.response.InvoiceDto;
import ma.dentalPro.dto.invoice.response.InvoiceLineDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.invoice.api.InvoiceService;
import ma.dentalPro.service.invoice.exception.InvoiceAccessDeniedException;
import ma.dentalPro.ui.modules.invoice.controller.api.InvoiceController;

import java.time.LocalDate;
import java.util.List;

public class InvoiceControllerImpl implements InvoiceController {

    /** Privilege codes stored in the privileges table (see schema.sql). */
    public static final String INVOICE_READ = "INVOICE_READ";
    public static final String INVOICE_CREATE = "INVOICE_CREATE";
    public static final String INVOICE_VALIDATE = "INVOICE_VALIDATE";

    private final InvoiceService service;

    public InvoiceControllerImpl(InvoiceService service) {
        if (service == null) {
            throw new IllegalArgumentException("InvoiceService cannot be null.");
        }

        this.service = service;
    }

    @Override
    public InvoiceDto createFromConsultation(Long consultationId, UserPrincipal principal) {
        requirePrivilege(principal, INVOICE_CREATE);

        return service.createFromConsultation(consultationId, principal.id());
    }

    @Override
    public InvoiceDto findById(Long invoiceId, UserPrincipal principal) {
        requirePrivilege(principal, INVOICE_READ);

        return service.findById(invoiceId);
    }

    @Override
    public InvoiceDto findByNumber(String number, UserPrincipal principal) {
        requirePrivilege(principal, INVOICE_READ);

        return service.findByNumber(number);
    }

    @Override
    public InvoiceDto findByConsultationId(Long consultationId, UserPrincipal principal) {
        requirePrivilege(principal, INVOICE_READ);

        return service.findByConsultationId(consultationId);
    }

    @Override
    public List<InvoiceDto> findAll(UserPrincipal principal) {
        requirePrivilege(principal, INVOICE_READ);

        return service.findAll();
    }

    @Override
    public List<InvoiceDto> findByPatientId(Long patientId, UserPrincipal principal) {
        requirePrivilege(principal, INVOICE_READ);

        return service.findByPatientId(patientId);
    }

    @Override
    public List<InvoiceDto> findByDateRange(
            LocalDate start, LocalDate end, UserPrincipal principal) {

        requirePrivilege(principal, INVOICE_READ);

        return service.findByDateRange(start, end);
    }

    @Override
    public List<InvoiceLineDto> getLines(Long invoiceId, UserPrincipal principal) {
        requirePrivilege(principal, INVOICE_READ);

        return service.findById(invoiceId).lines();
    }

    @Override
    public InvoiceDto validate(Long invoiceId, UserPrincipal principal) {
        requirePrivilege(principal, INVOICE_VALIDATE);

        return service.validate(invoiceId);
    }

    @Override
    public void exportPdf(Long invoiceId, java.nio.file.Path outputPath, UserPrincipal principal) {
        requirePrivilege(principal, INVOICE_READ);

        service.exportInvoice(invoiceId, outputPath);
    }

    private static void requirePrivilege(UserPrincipal principal, String privilege) {
        if (principal == null) {
            throw new InvoiceAccessDeniedException(
                    "A connected user is required.");
        }

        var privileges = principal.privileges();

        if (privileges == null || !privileges.contains(privilege)) {
            throw new InvoiceAccessDeniedException(
                    "Missing privilege: " + privilege);
        }
    }
}
