package ma.dentalPro.repository.mySql.invoice;

import ma.dentalPro.domain.enums.InvoiceStatus;
import ma.dentalPro.domain.invoice.Invoice;
import ma.dentalPro.domain.invoice.InvoiceCalculator;
import ma.dentalPro.domain.invoice.InvoiceLine;
import ma.dentalPro.shared.RepositoryException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs the real SQL of InvoiceRepoImpl against an in-memory H2 database.
 * Transactions are the service's job, so none are tested here.
 */
class InvoiceRepoImplTest {

    private static final LocalDateTime NOW =
            LocalDateTime.of(2026, 11, 19, 14, 30, 45);

    private InvoiceTestDb db;
    private InvoiceRepoImpl repo;

    @BeforeEach
    void setUp() throws Exception {
        db = new InvoiceTestDb();
        repo = new InvoiceRepoImpl(db.connection);
    }

    @AfterEach
    void tearDown() throws Exception {
        db.close();
    }

    // ------------------------------------------------------------------
    // save
    // ------------------------------------------------------------------

    @Test
    void saveInsertsTheInvoiceAndItsLines() throws Exception {
        long consultation = db.validatedConsultation(db.newDossier());
        long filling = db.addProcedure(consultation, "Filling", 2, "150.00");
        long crown = db.addProcedure(consultation, "Crown", 1, "500.00");

        Invoice saved = repo.save(draft(consultation, NOW,
                line(filling, "Filling", 2, "150.00"),
                line(crown, "Crown", 1, "500.00")));

        assertNotNull(saved.getId());
        assertEquals(String.format("INV-2026-%06d", saved.getId()),
                saved.getNumber());
        assertEquals(consultation, saved.getConsultationId());
        assertEquals(InvoiceStatus.DRAFT, saved.getStatus());
        assertEquals(9L, saved.getAuthorId());
        assertEquals(NOW, saved.getInvoiceDate());
        assertEquals(new BigDecimal("800.00"), saved.getTotalAmount());
        assertNull(saved.getValidatedAt());

        List<InvoiceLine> lines = saved.getLines();
        assertEquals(2, lines.size());
        assertNotNull(lines.get(0).getId());
        assertEquals(saved.getId(), lines.get(0).getInvoiceId());
        assertEquals(filling, lines.get(0).getConsultationProcedureId());
        assertEquals("Filling", lines.get(0).getLabel());
        assertEquals(2, lines.get(0).getQuantity());
        assertEquals(new BigDecimal("150.00"), lines.get(0).getUnitPrice());
        assertEquals(new BigDecimal("300.00"), lines.get(0).getLineAmount());
        assertEquals("Crown", lines.get(1).getLabel());
    }

    @Test
    void saveRefusesASecondInvoiceForTheSameConsultation() throws Exception {
        long consultation = db.validatedConsultation(db.newDossier());
        long procedure = db.addProcedure(consultation, "Filling", 1, "100.00");

        repo.save(draft(consultation, NOW, line(procedure, "Filling", 1, "100.00")));

        assertThrows(RepositoryException.class, () ->
                repo.save(draft(consultation, NOW,
                        line(procedure, "Filling", 1, "100.00"))));
    }

    @Test
    void saveRejectsNull() {
        assertThrows(RepositoryException.class, () -> repo.save(null));
    }

    // ------------------------------------------------------------------
    // finders
    // ------------------------------------------------------------------

    @Test
    void findByIdNumberAndConsultationReturnTheSameInvoice() throws Exception {
        Invoice saved = saveInvoice(NOW, db.newDossier(), "Filling", 1, "150.00");

        assertEquals(saved.getId(), repo.findById(saved.getId()).orElseThrow().getId());
        assertEquals(saved.getId(),
                repo.findByNumber(saved.getNumber()).orElseThrow().getId());
        assertEquals(saved.getId(),
                repo.findByConsultationId(saved.getConsultationId())
                        .orElseThrow().getId());
        assertEquals(saved.getId(),
                repo.findByIdForUpdate(saved.getId()).orElseThrow().getId());
        assertEquals(1, repo.findById(saved.getId()).orElseThrow().getLines().size());
    }

    @Test
    void findersReturnEmptyWhenNothingMatches() {
        assertEquals(Optional.empty(), repo.findById(1L));
        assertEquals(Optional.empty(), repo.findByIdForUpdate(1L));
        assertEquals(Optional.empty(), repo.findByNumber("INV-0"));
        assertEquals(Optional.empty(), repo.findByConsultationId(1L));
        assertTrue(repo.findAll().isEmpty());
        assertTrue(repo.findByPatientId(1L).isEmpty());
    }

    @Test
    void findersReturnEmptyForNullArguments() {
        assertEquals(Optional.empty(), repo.findById(null));
        assertEquals(Optional.empty(), repo.findByIdForUpdate(null));
        assertEquals(Optional.empty(), repo.findByNumber(null));
        assertEquals(Optional.empty(), repo.findByConsultationId(null));
        assertTrue(repo.findByPatientId(null).isEmpty());
    }

    @Test
    void findAllReturnsNewestFirstWithTheirLines() throws Exception {
        Invoice older = saveInvoice(NOW.minusDays(3), db.newDossier(), "Filling", 1, "100.00");
        Invoice newer = saveInvoice(NOW, db.newDossier(), "Crown", 2, "200.00");

        List<Invoice> all = repo.findAll();

        assertEquals(List.of(newer.getId(), older.getId()), ids(all));
        assertEquals("Crown", all.get(0).getLines().get(0).getLabel());
        assertEquals("Filling", all.get(1).getLines().get(0).getLabel());
    }

    @Test
    void findByPatientIdOnlyReturnsThatPatientsInvoices() throws Exception {
        long patientA = db.newPatient();
        long patientB = db.newPatient();

        long dossierA = db.dossierOf(patientA);
        long dossierB = db.dossierOf(patientB);

        Invoice a1 = saveInvoice(NOW.minusDays(1), dossierA, "Filling", 1, "100.00");
        Invoice a2 = saveInvoice(NOW, dossierA, "Crown", 1, "200.00");
        saveInvoice(NOW, dossierB, "Scaling", 1, "50.00");

        assertEquals(List.of(a2.getId(), a1.getId()),
                ids(repo.findByPatientId(patientA)));
        assertTrue(repo.findByPatientId(999L).isEmpty());
    }

    @Test
    void findByDateRangeIncludesBothEndDates() throws Exception {
        Invoice first = saveInvoice(LocalDateTime.of(2026, 11, 10, 9, 0, 0),
                db.newDossier(), "A", 1, "10.00");
        Invoice second = saveInvoice(LocalDateTime.of(2026, 11, 20, 18, 0, 0),
                db.newDossier(), "B", 1, "10.00");
        Invoice third = saveInvoice(LocalDateTime.of(2026, 11, 30, 23, 59, 59),
                db.newDossier(), "C", 1, "10.00");

        assertEquals(List.of(second.getId(), first.getId()),
                ids(repo.findByDateRange(
                        LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 20))));

        assertEquals(List.of(third.getId()),
                ids(repo.findByDateRange(
                        LocalDate.of(2026, 11, 21), LocalDate.of(2026, 11, 30))));

        assertTrue(repo.findByDateRange(
                LocalDate.of(2026, 11, 11), LocalDate.of(2026, 11, 19)).isEmpty());
    }

    // ------------------------------------------------------------------
    // markValidated
    // ------------------------------------------------------------------

    @Test
    void markValidatedSetsStatusAndTimeOnlyOnce() throws Exception {
        Invoice saved = saveInvoice(NOW, db.newDossier(), "Filling", 1, "150.00");
        LocalDateTime later = NOW.plusHours(2);

        assertTrue(repo.markValidated(saved.getId(), later));

        Invoice reloaded = repo.findById(saved.getId()).orElseThrow();
        assertEquals(InvoiceStatus.VALIDATED, reloaded.getStatus());
        assertEquals(later, reloaded.getValidatedAt());

        // already validated: nothing changes, and it says so
        assertFalse(repo.markValidated(saved.getId(), later.plusHours(1)));
        assertEquals(later,
                repo.findById(saved.getId()).orElseThrow().getValidatedAt());
    }

    @Test
    void markValidatedReturnsFalseForUnknownInvoiceOrNullArguments() {
        assertFalse(repo.markValidated(999L, NOW));
        assertFalse(repo.markValidated(null, NOW));
        assertFalse(repo.markValidated(1L, null));
    }

    // ------------------------------------------------------------------
    // shared connection
    // ------------------------------------------------------------------

    @Test
    void neverClosesOrCommitsTheSharedConnection() throws Exception {
        saveInvoice(NOW, db.newDossier(), "Filling", 1, "150.00");
        repo.findAll();
        repo.findById(1L);
        repo.markValidated(1L, NOW);

        assertFalse(db.connection.isClosed());
        assertTrue(db.connection.getAutoCommit(),
                "the repository must leave transaction handling to the service");
    }

    // ------------------------------------------------------------------
    // fixtures
    // ------------------------------------------------------------------

    private static InvoiceLine line(long procedureId, String label, int quantity, String price) {
        return InvoiceCalculator.buildLine(
                procedureId, label, quantity, new BigDecimal(price));
    }

    private static Invoice draft(long consultationId, LocalDateTime date, InvoiceLine... lines) {
        Invoice invoice = new Invoice();
        invoice.setConsultationId(consultationId);
        invoice.setInvoiceDate(date);
        invoice.setStatus(InvoiceStatus.DRAFT);
        invoice.setAuthorId(9L);
        invoice.setLines(List.of(lines));
        invoice.setTotalAmount(InvoiceCalculator.total(invoice.getLines()));
        return invoice;
    }

    private Invoice saveInvoice(
            LocalDateTime date, long dossierId, String label, int quantity, String price
    ) throws SQLException {

        long consultation = db.validatedConsultation(dossierId);
        long procedure = db.addProcedure(consultation, label, quantity, price);

        return repo.save(draft(consultation, date, line(procedure, label, quantity, price)));
    }

    private static List<Long> ids(List<Invoice> invoices) {
        return invoices.stream().map(Invoice::getId).toList();
    }
}
