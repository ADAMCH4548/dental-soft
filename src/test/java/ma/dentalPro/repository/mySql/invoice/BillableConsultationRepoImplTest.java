package ma.dentalPro.repository.mySql.invoice;

import ma.dentalPro.domain.invoice.BillableConsultation;
import ma.dentalPro.domain.invoice.InvoiceLine;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BillableConsultationRepoImplTest {

    private InvoiceTestDb db;
    private BillableConsultationRepoImpl repo;

    @BeforeEach
    void setUp() throws Exception {
        db = new InvoiceTestDb();
        repo = new BillableConsultationRepoImpl(db.connection);
    }

    @AfterEach
    void tearDown() throws Exception {
        db.close();
    }

    @Test
    void returnsAValidatedConsultationWithItsProcedureLines() throws Exception {
        long consultation = db.validatedConsultation(db.newDossier());
        long filling = db.addProcedure(consultation, "Filling", 2, "150.00");
        long crown = db.addProcedure(consultation, "Crown", 1, "500.00");

        BillableConsultation result =
                repo.findByIdForUpdate(consultation).orElseThrow();

        assertEquals(consultation, result.id());
        assertTrue(result.validated());

        List<InvoiceLine> lines = result.procedures();
        assertEquals(2, lines.size());
        assertEquals(filling, lines.get(0).getConsultationProcedureId());
        assertEquals("Filling", lines.get(0).getLabel());
        assertEquals(2, lines.get(0).getQuantity());
        assertEquals(new BigDecimal("150.00"), lines.get(0).getUnitPrice());
        assertEquals(new BigDecimal("300.00"), lines.get(0).getLineAmount());
        assertEquals(crown, lines.get(1).getConsultationProcedureId());
        assertEquals(new BigDecimal("500.00"), lines.get(1).getLineAmount());
    }

    @Test
    void reportsAConsultationThatIsNotValidated() throws Exception {
        long consultation = db.newConsultation(db.newDossier(), "IN_PROGRESS");
        db.addProcedure(consultation, "Filling", 1, "100.00");

        BillableConsultation result =
                repo.findByIdForUpdate(consultation).orElseThrow();

        assertFalse(result.validated());
        assertEquals(1, result.procedures().size());
    }

    @Test
    void aConsultationWithoutProceduresHasAnEmptyList() throws Exception {
        long consultation = db.validatedConsultation(db.newDossier());

        assertTrue(repo.findByIdForUpdate(consultation)
                .orElseThrow().procedures().isEmpty());
    }

    @Test
    void onlyReturnsTheProceduresOfThatConsultation() throws Exception {
        long first = db.validatedConsultation(db.newDossier());
        long second = db.validatedConsultation(db.newDossier());
        db.addProcedure(first, "A", 1, "10.00");
        db.addProcedure(second, "B", 1, "20.00");

        List<InvoiceLine> lines =
                repo.findByIdForUpdate(first).orElseThrow().procedures();

        assertEquals(1, lines.size());
        assertEquals("A", lines.get(0).getLabel());
    }

    @Test
    void returnsEmptyForAnUnknownConsultationOrNullId() {
        assertEquals(Optional.empty(), repo.findByIdForUpdate(999L));
        assertEquals(Optional.empty(), repo.findByIdForUpdate(null));
    }

    @Test
    void neverClosesTheSharedConnection() throws Exception {
        long consultation = db.validatedConsultation(db.newDossier());

        repo.findByIdForUpdate(consultation);

        assertFalse(db.connection.isClosed());
        assertTrue(db.connection.getAutoCommit());
    }
}
