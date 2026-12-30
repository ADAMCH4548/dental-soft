package ma.dentalPro.service.invoice.impl;

import ma.dentalPro.domain.enums.InvoiceStatus;
import ma.dentalPro.domain.invoice.Invoice;
import ma.dentalPro.domain.invoice.InvoiceCalculator;
import ma.dentalPro.dto.invoice.response.InvoiceDto;
import ma.dentalPro.service.invoice.api.InvoicePdfService;
import ma.dentalPro.service.invoice.exception.InvoiceException;
import ma.dentalPro.service.invoice.exception.InvoiceNotFoundException;
import ma.dentalPro.service.invoice.exception.InvoiceRuleException;
import ma.dentalPro.service.shared.exception.ServiceException;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static ma.dentalPro.service.invoice.impl.FakeBillableConsultationRepo.consultation;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InvoiceServiceImplTest {

    /** 14:30:45.678 UTC: the fraction must be dropped. */
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-11-19T14:30:45.678Z"), ZoneOffset.UTC);

    private static final LocalDateTime NOW =
            LocalDateTime.of(2026, 11, 19, 14, 30, 45);

    private FakeInvoiceRepo invoices;
    private FakeBillableConsultationRepo consultations;
    private RecordingConnection connection;
    private InvoicePdfService pdfService;
    private InvoiceServiceImpl service;

    @BeforeEach
    void setUp() {
        invoices = new FakeInvoiceRepo();
        consultations = new FakeBillableConsultationRepo();
        connection = new RecordingConnection();
        pdfService = new InvoicePdfServiceImpl("Clinic", "Address", "0500");

        service = new InvoiceServiceImpl(
                invoices,
                consultations,
                new JdbcTransactionManager(connection.connection()),
                pdfService,
                CLOCK);
    }

    private static Invoice invoice(long id, String number, long consultationId) {
        Invoice invoice = new Invoice();
        invoice.setId(id);
        invoice.setNumber(number);
        invoice.setConsultationId(consultationId);
        invoice.setStatus(InvoiceStatus.DRAFT);
        invoice.setTotalAmount(new BigDecimal("100.00"));
        invoice.addLine(InvoiceCalculator.buildLine(
                1L, "Filling", 1, new BigDecimal("100.00")));
        return invoice;
    }

    // --- construction -----------------------------------------------------

    @Test
    void constructorRejectsMissingDependencies() {
        JdbcTransactionManager tx =
                new JdbcTransactionManager(connection.connection());

        for (var broken : new org.junit.jupiter.api.function.Executable[]{
                () -> new InvoiceServiceImpl(null, consultations, tx, pdfService),
                () -> new InvoiceServiceImpl(invoices, null, tx, pdfService),
                () -> new InvoiceServiceImpl(invoices, consultations, null, pdfService),
                () -> new InvoiceServiceImpl(invoices, consultations, tx, null)}) {
            assertThrows(IllegalArgumentException.class, broken);
        }
    }

    // --- createFromConsultation: success ----------------------------------

    @Test
    void createBuildsADraftInvoiceFromTheProcedures() {
        consultations.add(consultation(10, true,
                2, "150.00",
                1, "500.00"));

        InvoiceDto dto = service.createFromConsultation(10L, 5L);

        assertEquals(InvoiceStatus.DRAFT, dto.status());
        assertEquals(10L, dto.consultationId());
        assertEquals(new BigDecimal("800.00"), dto.totalAmount());
        assertEquals(NOW, dto.invoiceDate());
        assertNull(dto.validatedAt());
        assertEquals("INV-2026-000001", dto.number());

        assertEquals(2, dto.lines().size());
        assertEquals(new BigDecimal("300.00"), dto.lines().get(0).lineAmount());
        assertEquals(new BigDecimal("500.00"), dto.lines().get(1).lineAmount());
    }

    @Test
    void createRecordsTheAuthorOnTheSavedInvoice() {
        consultations.add(consultation(10, true, 1, "100.00"));

        service.createFromConsultation(10L, 5L);

        assertEquals(5L, invoices.invoices.get(1L).getAuthorId());
    }

    @Test
    void createLocksTheConsultationAndCommits() {
        consultations.add(consultation(10, true, 1, "100.00"));

        service.createFromConsultation(10L, 5L);

        assertEquals(List.of(10L), consultations.lockedIds);
        assertTrue(connection.committed());
        assertFalse(connection.rolledBack());
        assertEquals("setAutoCommit(true)",
                connection.events.get(connection.events.size() - 1));
    }

    // --- createFromConsultation: rule violations --------------------------

    @Test
    void createRejectsAnUnknownConsultation() {
        InvoiceRuleException e = assertThrows(InvoiceRuleException.class,
                () -> service.createFromConsultation(99L, 5L));

        assertTrue(e.getMessage().contains("99"));
        assertNothingSavedAndRolledBack();
    }

    @Test
    void createRejectsAConsultationThatIsNotValidated() {
        consultations.add(consultation(10, false, 1, "100.00"));

        assertThrows(InvoiceRuleException.class,
                () -> service.createFromConsultation(10L, 5L));

        assertNothingSavedAndRolledBack();
    }

    @Test
    void createRejectsASecondInvoiceForTheSameConsultation() {
        consultations.add(consultation(10, true, 1, "100.00"));
        invoices.add(invoice(1, "INV-2026-000001", 10));

        assertThrows(InvoiceRuleException.class,
                () -> service.createFromConsultation(10L, 5L));

        assertNothingSavedAndRolledBack();
    }

    @Test
    void createRejectsAConsultationWithoutProcedures() {
        consultations.add(consultation(10, true));

        assertThrows(InvoiceRuleException.class,
                () -> service.createFromConsultation(10L, 5L));

        assertNothingSavedAndRolledBack();
    }

    @Test
    void createRejectsAZeroTotal() {
        consultations.add(consultation(10, true, 1, "0.00", 3, "0"));

        assertThrows(InvoiceRuleException.class,
                () -> service.createFromConsultation(10L, 5L));

        assertNothingSavedAndRolledBack();
    }

    @Test
    void createAcceptsAZeroPricedLineIfTheTotalIsPositive() {
        consultations.add(consultation(10, true, 1, "0.00", 1, "50.00"));

        InvoiceDto dto = service.createFromConsultation(10L, 5L);

        assertEquals(new BigDecimal("50.00"), dto.totalAmount());
        assertEquals(2, dto.lines().size());
    }

    @Test
    void createWrapsTechnicalFailuresAndRollsBack() {
        consultations.add(consultation(10, true, 1, "100.00"));
        invoices.failOnSave = true;

        ServiceException e = assertThrows(ServiceException.class,
                () -> service.createFromConsultation(10L, 5L));

        assertFalse(e instanceof InvoiceException);
        assertTrue(connection.rolledBack());
        assertFalse(connection.committed());
    }

    @Test
    void createRejectsInvalidIdsWithoutOpeningATransaction() {
        for (Long bad : new Long[]{null, 0L, -3L}) {
            assertThrows(IllegalArgumentException.class,
                    () -> service.createFromConsultation(bad, 5L));
            assertThrows(IllegalArgumentException.class,
                    () -> service.createFromConsultation(10L, bad));
        }

        assertTrue(connection.events.isEmpty());
        assertTrue(consultations.lockedIds.isEmpty());
    }

    private void assertNothingSavedAndRolledBack() {
        assertEquals(0, invoices.saveCalls);
        assertTrue(connection.rolledBack());
        assertFalse(connection.committed());
    }

    // --- validate ---------------------------------------------------------

    @Test
    void validateMovesTheInvoiceToValidatedWithTheCurrentTime() {
        invoices.add(invoice(3, "INV-2026-000003", 12));

        InvoiceDto dto = service.validate(3L);

        assertEquals(InvoiceStatus.VALIDATED, dto.status());
        assertEquals(NOW, dto.validatedAt());
        assertEquals(NOW, invoices.lastValidatedAt);
        assertTrue(connection.committed());
        assertFalse(connection.rolledBack());
    }

    @Test
    void validateThrowsNotFoundForAnUnknownInvoice() {
        assertThrows(InvoiceNotFoundException.class,
                () -> service.validate(99L));

        assertTrue(connection.rolledBack());
    }

    @Test
    void validateRejectsAnInvoiceThatIsAlreadyValidated() {
        Invoice validated = invoice(3, "INV-2026-000003", 12);
        validated.setStatus(InvoiceStatus.VALIDATED);
        validated.setValidatedAt(NOW);
        invoices.add(validated);

        assertThrows(InvoiceRuleException.class, () -> service.validate(3L));

        assertEquals(0, invoices.markValidatedCalls);
        assertTrue(connection.rolledBack());
    }

    @Test
    void validateRejectsAZeroTotal() {
        Invoice zero = invoice(3, "INV-2026-000003", 12);
        zero.setTotalAmount(new BigDecimal("0.00"));
        invoices.add(zero);

        assertThrows(InvoiceRuleException.class, () -> service.validate(3L));

        assertEquals(0, invoices.markValidatedCalls);
    }

    @Test
    void validateRejectsATotalThatDoesNotMatchTheLines() {
        Invoice tampered = invoice(3, "INV-2026-000003", 12);
        tampered.setTotalAmount(new BigDecimal("1.00"));
        invoices.add(tampered);

        assertThrows(InvoiceRuleException.class, () -> service.validate(3L));

        assertEquals(0, invoices.markValidatedCalls);
        assertTrue(tampered.isDraft());
    }

    @Test
    void validateRejectsWhenNoRowWasChanged() {
        invoices.add(invoice(3, "INV-2026-000003", 12));
        invoices.refuseMarkValidated = true;

        assertThrows(InvoiceRuleException.class, () -> service.validate(3L));

        assertTrue(connection.rolledBack());
    }

    @Test
    void validateRejectsInvalidIds() {
        for (Long bad : new Long[]{null, 0L, -1L}) {
            assertThrows(IllegalArgumentException.class,
                    () -> service.validate(bad));
        }

        assertTrue(connection.events.isEmpty());
    }

    // --- findById ---------------------------------------------------------

    @Test
    void findByIdReturnsTheInvoiceAsADto() {
        invoices.add(invoice(4, "INV-2026-000004", 12));

        InvoiceDto dto = service.findById(4L);

        assertEquals(4L, dto.id());
        assertEquals("INV-2026-000004", dto.number());
        assertEquals(1, dto.lines().size());
    }

    @Test
    void findByIdThrowsNotFoundWhenMissing() {
        assertThrows(InvoiceNotFoundException.class,
                () -> service.findById(99L));
    }

    @Test
    void findByIdRejectsInvalidId() {
        for (Long bad : new Long[]{null, 0L, -1L}) {
            assertThrows(IllegalArgumentException.class,
                    () -> service.findById(bad));
        }
    }

    // --- findByNumber -----------------------------------------------------

    @Test
    void findByNumberTrimsTheNumber() {
        invoices.add(invoice(1, "INV-2026-000001", 10));

        assertEquals(1L, service.findByNumber("  INV-2026-000001 ").id());
        assertEquals("INV-2026-000001", invoices.lastNumber);
    }

    @Test
    void findByNumberRejectsBlankNumber() {
        for (String bad : new String[]{null, "", "   "}) {
            assertThrows(IllegalArgumentException.class,
                    () -> service.findByNumber(bad));
        }
    }

    @Test
    void findByNumberThrowsNotFoundWhenMissing() {
        assertThrows(InvoiceNotFoundException.class,
                () -> service.findByNumber("INV-2026-999999"));
    }

    // --- findByConsultationId --------------------------------------------

    @Test
    void findByConsultationIdReturnsTheInvoice() {
        invoices.add(invoice(1, "INV-2026-000001", 10));

        assertEquals(1L, service.findByConsultationId(10L).id());
    }

    @Test
    void findByConsultationIdThrowsNotFoundWhenMissing() {
        assertThrows(InvoiceNotFoundException.class,
                () -> service.findByConsultationId(10L));
    }

    @Test
    void findByConsultationIdRejectsInvalidId() {
        assertThrows(IllegalArgumentException.class,
                () -> service.findByConsultationId(0L));
        assertThrows(IllegalArgumentException.class,
                () -> service.findByConsultationId(null));
    }

    // --- lists ------------------------------------------------------------

    @Test
    void findAllReturnsEveryInvoiceAsDtos() {
        invoices.add(invoice(1, "A", 10)).add(invoice(2, "B", 11));

        assertEquals(List.of(1L, 2L),
                service.findAll().stream().map(InvoiceDto::id).toList());
    }

    @Test
    void findByPatientIdDelegates() {
        invoices.listResult = List.of(invoice(1, "A", 10));

        List<InvoiceDto> result = service.findByPatientId(7L);

        assertEquals(1, result.size());
        assertEquals(7L, invoices.lastPatientId);
    }

    @Test
    void findByPatientIdRejectsInvalidId() {
        assertThrows(IllegalArgumentException.class,
                () -> service.findByPatientId(null));
        assertThrows(IllegalArgumentException.class,
                () -> service.findByPatientId(0L));
        assertNull(invoices.lastPatientId);
    }

    @Test
    void findByDateRangeDelegatesWithBothDates() {
        LocalDate start = LocalDate.of(2026, 11, 1);
        LocalDate end = LocalDate.of(2026, 11, 30);

        service.findByDateRange(start, end);

        assertEquals(start, invoices.lastStart);
        assertEquals(end, invoices.lastEnd);
    }

    @Test
    void findByDateRangeAcceptsASingleDay() {
        LocalDate day = LocalDate.of(2026, 11, 19);

        service.findByDateRange(day, day);

        assertEquals(day, invoices.lastStart);
    }

    @Test
    void findByDateRangeRejectsMissingOrReversedDates() {
        LocalDate day = LocalDate.of(2026, 11, 19);

        assertThrows(IllegalArgumentException.class,
                () -> service.findByDateRange(null, day));
        assertThrows(IllegalArgumentException.class,
                () -> service.findByDateRange(day, null));
        assertThrows(IllegalArgumentException.class,
                () -> service.findByDateRange(day, day.minusDays(1)));

        assertNull(invoices.lastStart);
    }
}
