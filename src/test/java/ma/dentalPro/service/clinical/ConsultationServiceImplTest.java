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
}
