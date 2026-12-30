package ma.dentalPro.service.patient;

import ma.dentalPro.dto.patient.request.DossierMedicalUpdateRequest;
import ma.dentalPro.repository.mySql.patient.DossierMedicalRepoImpl;
import ma.dentalPro.service.patient.impl.DossierMedicalServiceImpl;
import ma.dentalPro.service.shared.exception.ServiceException;
import ma.dentalPro.testsupport.AppTestDb;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class DossierMedicalServiceTest {
    private AppTestDb db;
    private DossierMedicalServiceImpl service;

    @BeforeEach void open() throws Exception {
        db = new AppTestDb();
        service = new DossierMedicalServiceImpl(new DossierMedicalRepoImpl(db.connection));
    }

    @AfterEach void close() throws Exception { db.close(); }

    @Test void changesOnlyTheSelectedRecord() {
        var first = service.findByPatientId(1L);
        var second = service.findByPatientId(2L);
        assertTrue(service.update(new DossierMedicalUpdateRequest(first.id(), " DM-TEST ", 2L)));
        var updated = service.findByPatientId(1L);
        assertEquals("DM-TEST", updated.numero());
        assertEquals(1L, updated.patientId());
        assertEquals(2L, updated.medecinCreateurId());
        assertEquals(second, service.findByPatientId(2L));
    }

    @Test void rejectsBlankNumberWithoutChangingRecord() {
        var first = service.findByPatientId(1L);
        assertThrows(ServiceException.class, () ->
                service.update(new DossierMedicalUpdateRequest(first.id(), "  ", 2L)));
        assertEquals(first, service.findByPatientId(1L));
    }

    @Test void rejectsMissingRecordOrPatient() {
        assertThrows(ServiceException.class, () -> service.findByPatientId(null));
        assertThrows(ServiceException.class, () ->
                service.update(new DossierMedicalUpdateRequest(99999L, "DM-TEST", 2L)));
    }
}
