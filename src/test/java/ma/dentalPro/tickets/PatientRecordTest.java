package ma.dentalPro.tickets;

import ma.dentalPro.repository.mySql.clinical.*;
import ma.dentalPro.repository.mySql.invoice.*;
import ma.dentalPro.repository.mySql.patient.*;
import ma.dentalPro.service.clinical.impl.AppointmentServiceImpl;
import ma.dentalPro.service.clinical.impl.ConsultationServiceImpl;
import ma.dentalPro.service.invoice.impl.InvoicePdfServiceImpl;
import ma.dentalPro.service.invoice.impl.InvoiceServiceImpl;
import ma.dentalPro.service.patient.impl.*;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;
import ma.dentalPro.testsupport.AppTestDb;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;


class PatientRecordTest {
    private ReferenceRepoImpl references;
    private AppointmentRepoImpl appointmentRepo;
    private ConsultationServiceImpl consultations;
    private InvoiceServiceImpl invoices;
    private AppTestDb db;
    private JdbcTransactionManager tx;

    @BeforeEach void setUp() throws Exception {
        db = new AppTestDb();
        tx = new JdbcTransactionManager(db.connection);
        references = new ReferenceRepoImpl(db.connection);
        appointmentRepo = new AppointmentRepoImpl(db.connection);
        consultations = new ConsultationServiceImpl(new ConsultationRepoImpl(db.connection), appointmentRepo,
                new ProcedureRepoImpl(db.connection), references, tx);
        invoices = new InvoiceServiceImpl(new InvoiceRepoImpl(db.connection),
                new BillableConsultationRepoImpl(db.connection), tx, new InvoicePdfServiceImpl("C", "A", "T"));

        var id = consultations.startWalkIn(2L, 2L, "Contrôle").id();
        consultations.saveNotes(id, 2L, new ma.dentalPro.dto.consultation.request.ConsultationNotesRequest(
                "Contrôle", "", "Carie"));
        consultations.addAct(id, 2L, new ma.dentalPro.dto.consultation.request.ConsultationActRequest(
                3L, 1, null, "26", ""));
        consultations.validate(id, 2L);
        invoices.createFromConsultation(id, 2L);
    }

    @AfterEach void tearDown() throws Exception { db.close(); }

    @Test void patientWithHistoryCannotBeDeleted() {
        var repo = new PatientRepoImpl(db.connection);
        var service = new PatientServiceImpl(repo,
                new AntecedentServiceImpl(new AntecedentRepoImpl(db.connection)),
                new PatientFormValidatorImpl(), tx);

        assertThrows(RuntimeException.class, () -> service.deleteById(2L));
        assertNotNull(service.findById(2L));
        assertTrue(service.deleteById(20L), "a patient without history can still be deleted");
    }

    @Test void historyContainsOnlyThatPatientsRecords() {
        assertEquals(1, consultations.findAll().stream().filter(c -> c.patientId() == 2).count());
        assertEquals(1, invoices.findByPatientId(2L).size());
        assertTrue(invoices.findByPatientId(20L).isEmpty());
        assertTrue(new AppointmentServiceImpl(appointmentRepo, references, tx).findByPatient(20L).isEmpty());
    }
}
