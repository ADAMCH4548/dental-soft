package ma.dentalPro.service.clinical;

import ma.dentalPro.dto.consultation.request.ConsultationActRequest;
import ma.dentalPro.dto.consultation.request.ConsultationNotesRequest;
import ma.dentalPro.domain.enums.ConsultationStatus;
import ma.dentalPro.repository.mySql.clinical.*;
import ma.dentalPro.service.clinical.impl.ConsultationServiceImpl;
import ma.dentalPro.service.shared.exception.BusinessRuleException;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;
import ma.dentalPro.testsupport.AppTestDb;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import ma.dentalPro.dto.document.request.CertificateRequest;
import ma.dentalPro.dto.document.request.PrescriptionItem;
import ma.dentalPro.dto.document.request.PrescriptionRequest;
import ma.dentalPro.service.clinical.impl.DocumentServiceImpl;

import static org.junit.jupiter.api.Assertions.*;

class ConsultationServiceImplTest {
    private static final long DOCTOR = 2, OTHER = 99;

    private AppTestDb db;
    private ConsultationServiceImpl service;

    @BeforeEach void setUp() throws Exception {
        db = new AppTestDb();
        var consultations = new ConsultationRepoImpl(db.connection);
        service = new ConsultationServiceImpl(consultations, new AppointmentRepoImpl(db.connection),
                new ProcedureRepoImpl(db.connection), new ReferenceRepoImpl(db.connection),
                new JdbcTransactionManager(db.connection));
    }

    @AfterEach void tearDown() throws Exception { db.close(); }

    private static ConsultationNotesRequest notes(String diagnosis) {
        return new ConsultationNotesRequest("Douleur", "", diagnosis);
    }

    private static ConsultationActRequest act(long procedureId, int quantity) {
        return new ConsultationActRequest(procedureId, quantity, null, "26", "");
    }

    private long ready() {
        var id = service.startWalkIn(5L, DOCTOR, "Douleur").id();
        service.saveNotes(id, DOCTOR, notes("Carie"));
        service.addAct(id, DOCTOR, act(3, 2));
        return id;
    }

    @Test void totalUsesCataloguePriceAndQuantity() {
        assertEquals(0, new BigDecimal("700.00").compareTo(service.findById(ready()).total()));
    }

    @Test void validationNeedsDiagnosisAndAct() {
        var id = service.startWalkIn(5L, DOCTOR, "").id();
        assertThrows(BusinessRuleException.class, () -> service.validate(id, DOCTOR));
        service.saveNotes(id, DOCTOR, notes("Carie"));
        assertThrows(BusinessRuleException.class, () -> service.validate(id, DOCTOR));
        service.addAct(id, DOCTOR, act(1, 1));
        assertEquals(ConsultationStatus.VALIDATED, service.validate(id, DOCTOR).status());
    }

    @Test void onlyTheOwnerCanWrite() {
        var id = ready();
        assertThrows(BusinessRuleException.class, () -> service.saveNotes(id, OTHER, notes("x")));
        assertThrows(BusinessRuleException.class, () -> service.validate(id, OTHER));
    }

    @Test void validatedConsultationIsLocked() {
        var id = ready();
        service.validate(id, DOCTOR);
        assertThrows(BusinessRuleException.class, () -> service.addAct(id, DOCTOR, act(1, 1)));
        assertThrows(BusinessRuleException.class, () -> service.saveNotes(id, DOCTOR, notes("autre")));
    }

    @Test void documentsBelongToOneVisit() {
        var docs = new DocumentServiceImpl(new DocumentRepoImpl(db.connection),
                new ConsultationRepoImpl(db.connection), "Cabinet", "Rabat", "0500");
        var id = ready();
        var request = new PrescriptionRequest(List.of(new PrescriptionItem("Produit test", "", "", "")));
        docs.createPrescription(id, DOCTOR, request);
        docs.createCertificate(id, DOCTOR, new CertificateRequest(2, "Test"));
        var saved = docs.findByConsultation(id);
        assertEquals(2, saved.size());
        assertTrue(saved.stream().anyMatch(item -> item.reference().startsWith("ORD-")
                && item.content().contains("Produit test")));
        assertTrue(saved.stream().anyMatch(item -> item.reference().startsWith("CERT-")
                && item.restDays() == 2));
        assertTrue(docs.findByConsultation(ready()).isEmpty());
    }

    @Test void refusesUnauthorizedOrInvalidDocuments() {
        var docs = new DocumentServiceImpl(new DocumentRepoImpl(db.connection),
                new ConsultationRepoImpl(db.connection), "Cabinet", "Rabat", "0500");
        var id = ready();
        assertThrows(BusinessRuleException.class, () -> docs.createPrescription(id, OTHER, "Test"));
        assertThrows(BusinessRuleException.class, () -> docs.createCertificate(id, OTHER, new CertificateRequest(1, "")));
        assertThrows(BusinessRuleException.class, () -> docs.createCertificate(id, DOCTOR, new CertificateRequest(91, "")));
        assertTrue(docs.findByConsultation(id).isEmpty());
    }
    @Test void actsBelongToTheSelectedPatient() {
        var id = ready();
        assertTrue(service.findByPatient(5L).stream().anyMatch(c -> c.id() == id));
        assertTrue(service.findByPatient(2L).stream().noneMatch(c -> c.id() == id));
    }

    @Test void prescriptionPdf(@org.junit.jupiter.api.io.TempDir java.nio.file.Path folder) throws Exception {
        var docs = new DocumentServiceImpl(new DocumentRepoImpl(db.connection),
                new ConsultationRepoImpl(db.connection), "Cabinet", "Rabat", "0500");
        var id = ready();
        docs.createPrescription(id, DOCTOR, "Produit test");
        var path = folder.resolve("ordonnance.pdf");
        docs.exportPdf(docs.findByConsultation(id).getFirst().id(), path);
        assertTrue(java.nio.file.Files.readString(path, java.nio.charset.StandardCharsets.ISO_8859_1).startsWith("%PDF-"));
    }
}
