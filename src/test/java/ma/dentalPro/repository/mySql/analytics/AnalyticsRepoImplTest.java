package ma.dentalPro.repository.mySql.analytics;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import ma.dentalPro.testsupport.AppTestDb;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Runs the real SQL on H2 with rows of March 2031, a year with no demo data. Doctor 2 (demo) and doctor 9101
 * (created here, since consultations only accept rows of the medecins table) share the invoices below.
 */
class AnalyticsRepoImplTest {
    private static final LocalDateTime FROM = LocalDateTime.of(2031, 3, 1, 0, 0);
    private static final LocalDateTime TO = LocalDateTime.of(2031, 4, 1, 0, 0);

    private AppTestDb db;
    private AnalyticsRepoImpl repo;

    @BeforeEach void setUp() throws Exception {
        db = new AppTestDb();
        repo = new AnalyticsRepoImpl(db.connection);

        exec("INSERT INTO utilisateurs (id_utilisateur, nom, prenom, email, login, mot_de_passe) VALUES "
                + "(9101, 'Test', 'Second', 'second@test.ma', 'second.test', 'x')");
        exec("INSERT INTO staff (id_utilisateur, matricule, fonction) VALUES (9101, 'MED-9101', 'Médecin dentiste')");
        exec("INSERT INTO medecins (id_utilisateur, specialite, numero_ordre) VALUES "
                + "(9101, 'Orthodontie', 'ODM-TEST-9101')");

        // 9001, 9002, 9005 and 9007 (draft invoice) belong to doctor 2; 9003 to doctor 9101; 9004 is still open.
        // 9006 is invoiced exactly at the end of the period and so must stay out of it.
        exec("INSERT INTO consultation (id, medical_record_id, doctor_id, consultation_date, reason, status) VALUES "
                + "(9001, 1, 2, '2031-03-05 09:00:00', 'a', 'VALIDATED'), "
                + "(9002, 2, 2, '2031-03-05 10:00:00', 'b', 'VALIDATED'), "
                + "(9003, 1, 9101, '2031-03-20 09:00:00', 'c', 'VALIDATED'), "
                + "(9004, 3, 2, '2031-03-21 09:00:00', 'd', 'IN_PROGRESS'), "
                + "(9005, 2, 2, '2031-03-31 23:30:00', 'e', 'VALIDATED'), "
                + "(9006, 3, 2, '2031-04-01 00:00:00', 'f', 'VALIDATED'), "
                + "(9007, 1, 2, '2031-03-25 09:00:00', 'g', 'VALIDATED')");
        exec("INSERT INTO invoice (id, number, consultation_id, invoice_date, total_amount, status, author_id, validated_at) VALUES "
                + "(9001, 'T-9001', 9001, '2031-03-05 08:00:00', 300.00, 'VALIDATED', 2, '2031-03-05 11:00:00'), "
                + "(9002, 'T-9002', 9002, '2031-03-05 08:00:00', 450.50, 'VALIDATED', 2, '2031-03-05 16:00:00'), "
                + "(9003, 'T-9003', 9003, '2031-03-20 08:00:00', 200.00, 'VALIDATED', 2, '2031-03-20 12:00:00'), "
                + "(9005, 'T-9005', 9005, '2031-03-31 08:00:00', 100.00, 'VALIDATED', 2, '2031-03-31 23:30:00'), "
                + "(9006, 'T-9006', 9006, '2031-04-01 00:00:00', 999.00, 'VALIDATED', 2, '2031-04-01 00:00:00'), "
                + "(9007, 'T-9007', 9007, '2031-03-25 08:00:00', 777.00, 'DRAFT', 2, NULL)");
        exec("INSERT INTO consultation_procedure (id, consultation_id, procedure_id, procedure_label, quantity, applied_price) VALUES "
                + "(9001, 9001, 2, 'Détartrage', 1, 300.00), "
                + "(9002, 9002, 3, 'Obturation', 1, 350.50), "
                + "(9003, 9003, 2, 'Détartrage', 2, 100.00), "
                + "(9004, 9002, 2, 'Détartrage', 1, 100.00)");
        exec("INSERT INTO invoice_line (id, invoice_id, consultation_procedure_id, label, quantity, unit_price, line_amount) VALUES "
                + "(9001, 9001, 9001, 'Détartrage', 1, 300.00, 300.00), "
                + "(9002, 9002, 9002, 'Obturation', 1, 350.50, 350.50), "
                + "(9003, 9002, 9004, 'Détartrage', 1, 100.00, 100.00), "
                + "(9004, 9003, 9003, 'Détartrage', 2, 100.00, 200.00)");
        exec("INSERT INTO appointment (id, medical_record_id, doctor_id, start_time, end_time, reason, status) VALUES "
                + "(9001, 1, 2, '2031-03-10 09:00:00', '2031-03-10 09:30:00', 'a', 'PLANNED'), "
                + "(9002, 2, 2, '2031-03-10 10:00:00', '2031-03-10 10:30:00', 'b', 'PLANNED'), "
                + "(9003, 3, 9101, '2031-03-11 09:00:00', '2031-03-11 09:30:00', 'c', 'PLANNED'), "
                + "(9004, 1, 2, '2031-03-12 09:00:00', '2031-03-12 09:30:00', 'd', 'CANCELLED'), "
                + "(9005, 2, 2, '2031-04-01 09:00:00', '2031-04-01 09:30:00', 'e', 'PLANNED')");
    }

    @AfterEach void tearDown() throws Exception { db.close(); }

    private void exec(String sql) throws SQLException {
        try (var statement = db.connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private static boolean same(String expected, BigDecimal actual) {
        return new BigDecimal(expected).compareTo(actual) == 0;
    }

    @Test void revenueByDayCountsValidatedInvoicesOnTheirValidationDay() {
        var days = repo.revenueByDay(FROM, TO, null);

        assertEquals(3, days.size());
        assertEquals(LocalDate.of(2031, 3, 5), days.get(0).day());
        assertEquals(2, days.get(0).invoiceCount());
        assertTrue(same("750.50", days.get(0).amount()));
        assertEquals(LocalDate.of(2031, 3, 20), days.get(1).day());
        assertTrue(same("200.00", days.get(1).amount()));
        assertEquals(LocalDate.of(2031, 3, 31), days.get(2).day());
        assertTrue(same("100.00", days.get(2).amount()), "la facture validée à 23:30 compte dans la période");
    }

    @Test void draftsAndInvoicesValidatedAfterThePeriodAreLeftOut() {
        var total = repo.revenueByDay(FROM, TO, null).stream()
                .map(d -> d.amount()).reduce(BigDecimal.ZERO, BigDecimal::add);

        assertTrue(same("1050.50", total), "ni le brouillon (777) ni la facture du 01/04 (999)");
        assertTrue(repo.revenueByDay(LocalDateTime.of(2031, 4, 2, 0, 0), LocalDateTime.of(2031, 5, 1, 0, 0), null).isEmpty());
    }

    @Test void revenueCanBeLimitedToOneDoctor() {
        var days = repo.revenueByDay(FROM, TO, 2L);

        assertEquals(2, days.size());
        assertEquals(LocalDate.of(2031, 3, 5), days.get(0).day());
        assertEquals(LocalDate.of(2031, 3, 31), days.get(1).day());
        assertEquals(1, repo.revenueByDay(FROM, TO, 9101L).size());
        assertTrue(repo.revenueByDay(FROM, TO, 77L).isEmpty());
    }

    @Test void revenueByDoctorIsSortedByAmountAndNamesTheDoctor() {
        var doctors = repo.revenueByDoctor(FROM, TO, null);

        assertEquals(2, doctors.size());
        assertEquals(2L, doctors.get(0).doctorId());
        assertEquals(3, doctors.get(0).invoiceCount());
        assertTrue(same("850.50", doctors.get(0).amount()));
        assertTrue(doctors.get(0).doctorName().startsWith("Dr "));
        assertEquals(9101L, doctors.get(1).doctorId());
        assertTrue(same("200.00", doctors.get(1).amount()));
        assertEquals(1, repo.revenueByDoctor(FROM, TO, 9101L).size());
    }

    @Test void proceduresAreGroupedByLabelAndSortedByAmount() {
        var procedures = repo.revenueByProcedure(FROM, TO, null, 10);

        assertEquals(2, procedures.size());
        assertEquals("Détartrage", procedures.get(0).label());
        assertEquals(4, procedures.get(0).quantity());
        assertTrue(same("600.00", procedures.get(0).amount()));
        assertEquals("Obturation", procedures.get(1).label());
        assertTrue(same("350.50", procedures.get(1).amount()));

        assertEquals(1, repo.revenueByProcedure(FROM, TO, null, 1).size());
        var ofDoctor = repo.revenueByProcedure(FROM, TO, 2L, 10);
        assertEquals(2, ofDoctor.get(0).quantity());
        assertTrue(same("400.00", ofDoctor.get(0).amount()));
    }

    @Test void activityCountsAppointmentsConsultationsAndNewPatients() {
        var clinic = repo.activity(FROM, TO, null);
        assertEquals(3, clinic.plannedAppointments());
        assertEquals(1, clinic.cancelledAppointments());
        assertEquals(5, clinic.validatedConsultations());
        assertEquals(0, clinic.newPatients());

        var doctor = repo.activity(FROM, TO, 2L);
        assertEquals(2, doctor.plannedAppointments());
        assertEquals(1, doctor.cancelledAppointments());
        assertEquals(4, doctor.validatedConsultations());
        assertNull(doctor.newPatients(), "les nouveaux patients ne sont pas attribuables à un médecin");
    }

    @Test void newPatientsAreTheMedicalRecordsCreatedInThePeriod() throws Exception {
        int records;
        try (var statement = db.connection.createStatement();
             var rs = statement.executeQuery("SELECT COUNT(*) FROM dossiers_medicaux")) {
            rs.next();
            records = rs.getInt(1);
        }
        var around = LocalDateTime.now();

        assertTrue(records > 0);
        assertEquals(records, repo.activity(around.minusDays(1), around.plusDays(1), null).newPatients());
    }
}
