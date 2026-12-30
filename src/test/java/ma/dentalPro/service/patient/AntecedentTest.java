package ma.dentalPro.service.patient;

import ma.dentalPro.testsupport.AppTestDb;
import ma.dentalPro.repository.mySql.patient.AntecedentRepoImpl;
import ma.dentalPro.service.patient.impl.AntecedentServiceImpl;
import ma.dentalPro.service.shared.exception.ServiceException;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AntecedentTest {
    @Test void riskIsLinkedOnlyToTheSelectedPatient() throws Exception {
        try (var db = new AppTestDb()) {
            var repo = new AntecedentRepoImpl(db.connection);
            var service = new AntecedentServiceImpl(repo);
            repo.replaceForPatient(1L, service.resolveActive(List.of(1L, 1L)));
            assertEquals(1, service.findByPatientId(1L).size());
            assertTrue(service.findByPatientId(2L).isEmpty());
            assertThrows(ServiceException.class, () -> service.resolveActive(List.of(999L)));
            repo.replaceForPatient(1L, List.of());
            assertTrue(service.findByPatientId(1L).isEmpty());
        }
    }
}
