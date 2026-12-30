package ma.dentalPro.service.invoice.impl;

import java.math.BigDecimal;
import ma.dentalPro.domain.enums.InvoiceStatus;
import ma.dentalPro.repository.mySql.invoice.BillableConsultationRepoImpl;
import ma.dentalPro.repository.mySql.invoice.InvoiceRepoImpl;
import ma.dentalPro.service.invoice.exception.InvoiceRuleException;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;
import ma.dentalPro.testsupport.AppTestDb;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class InvoiceDraftServiceTest {
    @Test void createsOnlyOneDraftForValidatedCare() throws Exception {
        try (var db = new AppTestDb(); var statement = db.connection.createStatement()) {
            var invoices = new InvoiceRepoImpl(db.connection);
            var service = new InvoiceDraftService(invoices,
                    new BillableConsultationRepoImpl(db.connection), new JdbcTransactionManager(db.connection));
            statement.executeUpdate("""
                    INSERT INTO consultation (id, medical_record_id, doctor_id, consultation_date, reason, status)
                    VALUES (1, 1, 2, CURRENT_TIMESTAMP, 'Contrôle', 'VALIDATED')
                    """);
            assertThrows(InvoiceRuleException.class, () -> service.createFromConsultation(1L, 3L));
            statement.executeUpdate("""
                    INSERT INTO consultation_procedure
                    (consultation_id, procedure_id, procedure_label, quantity, applied_price)
                    VALUES (1, 1, 'Consultation', 1, 200.00), (1, 2, 'Détartrage', 1, 400.00)
                    """);
            var bill = service.createFromConsultation(1L, 3L);
            assertEquals(InvoiceStatus.DRAFT, bill.status());
            assertEquals(new BigDecimal("600.00"), bill.totalAmount());
            assertEquals(2, bill.lines().size());
            assertThrows(InvoiceRuleException.class, () -> service.createFromConsultation(1L, 3L));
            assertEquals(1, invoices.findAll().size());
        }
    }
}
