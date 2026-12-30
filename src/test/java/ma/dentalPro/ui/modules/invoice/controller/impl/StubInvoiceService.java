package ma.dentalPro.ui.modules.invoice.controller.impl;

import ma.dentalPro.domain.enums.InvoiceStatus;
import ma.dentalPro.dto.invoice.response.InvoiceDto;
import ma.dentalPro.dto.invoice.response.InvoiceLineDto;
import ma.dentalPro.service.invoice.api.InvoiceService;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** InvoiceService that records the calls it receives and returns fixed data. */
class StubInvoiceService implements InvoiceService {

    final List<String> calls = new ArrayList<>();
    Long lastAuthorId;

    static final InvoiceDto INVOICE = new InvoiceDto(
            1L, "INV-2026-000001", 10L, null, new BigDecimal("300.00"),
            InvoiceStatus.DRAFT, null,
            List.of(new InvoiceLineDto(
                    5L, "Filling", 2,
                    new BigDecimal("150.00"), new BigDecimal("300.00"))));

    @Override
    public InvoiceDto createFromConsultation(Long consultationId, Long authorId) {
        calls.add("create");
        lastAuthorId = authorId;
        return INVOICE;
    }

    @Override
    public InvoiceDto findById(Long id) {
        calls.add("findById");
        return INVOICE;
    }

    @Override
    public InvoiceDto findByNumber(String number) {
        calls.add("findByNumber");
        return INVOICE;
    }

    @Override
    public InvoiceDto findByConsultationId(Long consultationId) {
        calls.add("findByConsultationId");
        return INVOICE;
    }

    @Override
    public List<InvoiceDto> findAll() {
        calls.add("findAll");
        return List.of(INVOICE);
    }

    @Override
    public List<InvoiceDto> findByPatientId(Long patientId) {
        calls.add("findByPatientId");
        return List.of(INVOICE);
    }

    @Override
    public List<InvoiceDto> findByDateRange(LocalDate start, LocalDate end) {
        calls.add("findByDateRange");
        return List.of(INVOICE);
    }

    @Override
    public InvoiceDto validate(Long invoiceId) {
        calls.add("validate");
        return INVOICE;
    }
    @Override
    public void exportInvoice(Long invoiceId, Path outputPath) {
        // TODO Auto-generated method stub

    }
}
