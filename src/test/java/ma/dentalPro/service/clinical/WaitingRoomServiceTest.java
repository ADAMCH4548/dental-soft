package ma.dentalPro.service.clinical;

import ma.dentalPro.repository.mySql.clinical.*;
import ma.dentalPro.service.clinical.impl.*;
import ma.dentalPro.service.shared.exception.BusinessRuleException;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;
import ma.dentalPro.testsupport.AppTestDb;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WaitingRoomServiceTest {
    @Test void oneArrivalAndOneVisitForTheSamePatient() throws Exception {
        try (var db = new AppTestDb()) {
            var tx = new JdbcTransactionManager(db.connection);
            var appointments = new AppointmentRepoImpl(db.connection);
            var refs = new ReferenceRepoImpl(db.connection);
            var consultations = new ConsultationServiceImpl(new ConsultationRepoImpl(db.connection),
                    appointments, new ProcedureRepoImpl(db.connection), refs, tx);
            var room = new WaitingRoomService(new WaitingRoomRepo(db.connection), appointments, refs,
                    consultations, tx);
            room.walkIn(1L, 2L, "Contrôle");
            assertThrows(BusinessRuleException.class, () -> room.walkIn(1L, 2L, "Doublon"));
            assertEquals(1, room.queue(2L).size());
            assertTrue(room.queue(99L).isEmpty());
            var entry = room.queue(2L).getFirst();
            assertThrows(BusinessRuleException.class, () -> room.start(entry.id(), 99L));
            var visit = room.start(entry.id(), 2L);
            assertEquals(1L, visit.patientId());
            assertTrue(room.queue(2L).isEmpty());
            assertThrows(BusinessRuleException.class, () -> room.start(entry.id(), 2L));
        }
    }
}
