package ma.dentalPro.dto.invoice.mapper;

import ma.dentalPro.domain.enums.InvoiceStatus;
import ma.dentalPro.domain.invoice.Invoice;
import ma.dentalPro.domain.invoice.InvoiceCalculator;
import ma.dentalPro.domain.invoice.InvoiceLine;
import ma.dentalPro.dto.invoice.response.InvoiceDto;
import ma.dentalPro.dto.invoice.response.InvoiceLineDto;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InvoiceDtoMapperTest {

    private static final LocalDateTime DATE =
            LocalDateTime.of(2026, 11, 19, 14, 30, 45);

    private static Invoice sampleInvoice() {
        InvoiceLine line = InvoiceCalculator.buildLine(
                5L, "Filling", 2, new BigDecimal("150.00"));
        line.setId(11L);
        line.setInvoiceId(1L);

        Invoice invoice = new Invoice();
        invoice.setId(1L);
        invoice.setNumber("INV-2026-000001");
        invoice.setConsultationId(10L);
        invoice.setInvoiceDate(DATE);
        invoice.setTotalAmount(new BigDecimal("300.00"));
        invoice.setStatus(InvoiceStatus.VALIDATED);
        invoice.setAuthorId(9L);
        invoice.setValidatedAt(DATE.plusHours(1));
        invoice.addLine(line);

        return invoice;
    }

    @Test
    void mapsEveryInvoiceField() {
        InvoiceDto dto = InvoiceDtoMapper.toDto(sampleInvoice());

        assertEquals(1L, dto.id());
        assertEquals("INV-2026-000001", dto.number());
        assertEquals(10L, dto.consultationId());
        assertEquals(DATE, dto.invoiceDate());
        assertEquals(new BigDecimal("300.00"), dto.totalAmount());
        assertEquals(InvoiceStatus.VALIDATED, dto.status());
        assertEquals(DATE.plusHours(1), dto.validatedAt());
        assertEquals(1, dto.lines().size());
    }

    @Test
    void mapsEveryLineField() {
        InvoiceLineDto dto = InvoiceDtoMapper.toDto(
                sampleInvoice().getLines().get(0));

        assertEquals(11L, dto.id());
        assertEquals("Filling", dto.label());
        assertEquals(2, dto.quantity());
        assertEquals(new BigDecimal("150.00"), dto.unitPrice());
        assertEquals(new BigDecimal("300.00"), dto.lineAmount());
    }

    @Test
    void doesNotExposeTheAuthorId() {
        for (var component : InvoiceDto.class.getRecordComponents()) {
            assertTrue(!component.getName().toLowerCase().contains("author"),
                    "InvoiceDto must not expose " + component.getName());
        }
    }

    @Test
    void nullInputsGiveNullOrEmpty() {
        assertNull(InvoiceDtoMapper.toDto((Invoice) null));
        assertNull(InvoiceDtoMapper.toDto((InvoiceLine) null));
        assertTrue(InvoiceDtoMapper.toDtos(null).isEmpty());
        assertTrue(InvoiceDtoMapper.toLineDtos(null).isEmpty());
    }

    @Test
    void mapsListsInOrder() {
        Invoice first = sampleInvoice();
        Invoice second = sampleInvoice();
        second.setId(2L);

        List<InvoiceDto> result =
                InvoiceDtoMapper.toDtos(List.of(first, second));

        assertEquals(List.of(1L, 2L),
                result.stream().map(InvoiceDto::id).toList());
    }

    @Test
    void invoiceWithoutLinesGivesEmptyLines() {
        assertTrue(InvoiceDtoMapper.toDto(new Invoice()).lines().isEmpty());
    }

    @Test
    void dtoLinesAreImmutable() {
        InvoiceDto dto = InvoiceDtoMapper.toDto(sampleInvoice());

        assertThrows(UnsupportedOperationException.class,
                () -> dto.lines().add(null));
    }

    @Test
    void dtoWithNullLinesHasEmptyLines() {
        InvoiceDto dto = new InvoiceDto(
                1L, "N", 2L, DATE, BigDecimal.TEN,
                InvoiceStatus.DRAFT, null, null);

        assertTrue(dto.lines().isEmpty());
    }
}
