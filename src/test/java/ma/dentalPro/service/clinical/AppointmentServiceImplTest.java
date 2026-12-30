package ma.dentalPro.service.clinical;

import ma.dentalPro.dto.appointment.request.AppointmentRequest;
import ma.dentalPro.domain.enums.AppointmentStatus;
import ma.dentalPro.repository.mySql.clinical.AppointmentRepoImpl;
import ma.dentalPro.repository.mySql.clinical.ReferenceRepoImpl;
import ma.dentalPro.service.clinical.impl.AppointmentServiceImpl;
import ma.dentalPro.service.shared.exception.BusinessRuleException;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;
import ma.dentalPro.testsupport.AppTestDb;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class AppointmentServiceImplTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-01T08:00:00Z"), ZoneOffset.UTC);
    private static final LocalDateTime TEN = LocalDateTime.of(2026, 12, 2, 10, 0);

    private AppTestDb db;
    private AppointmentServiceImpl service;

    @BeforeEach void setUp() throws Exception {
        db = new AppTestDb();
        service = new AppointmentServiceImpl(new AppointmentRepoImpl(db.connection),
                new ReferenceRepoImpl(db.connection), new JdbcTransactionManager(db.connection), CLOCK);
    }

    @AfterEach void tearDown() throws Exception { db.close(); }

    private static AppointmentRequest request(long patient, LocalDateTime start, int minutes) {
        return new AppointmentRequest(patient, 2L, start, start.plusMinutes(minutes), "Contrôle", null);
    }

    @Test void createsPlannedAppointment() {
        var created = service.create(request(1, TEN, 30));
        assertEquals(AppointmentStatus.PLANNED, created.status());
        assertEquals(1, service.findByDay(LocalDate.of(2026, 12, 2), null).size());
        assertEquals(1, service.findByPatient(1L).size());
    }

    @Test void refusesOverlapButAllowsBackToBack() {
        service.create(request(1, TEN, 30));
        assertThrows(BusinessRuleException.class, () -> service.create(request(2, TEN.plusMinutes(15), 30)));
        assertDoesNotThrow(() -> service.create(request(2, TEN.plusMinutes(30), 30)));
    }

    @Test void cancelledSlotCanBeReused() {
        var first = service.create(request(1, TEN, 30));
        service.cancel(first.id());
        assertDoesNotThrow(() -> service.create(request(2, TEN, 30)));
        assertThrows(BusinessRuleException.class, () -> service.cancel(first.id()));
    }

    @Test void movingAnAppointmentIgnoresItsOwnSlot() {
        var first = service.create(request(1, TEN, 30));
        var moved = service.update(first.id(), request(1, TEN.plusMinutes(10), 30));
        assertEquals(TEN.plusMinutes(10), moved.start());
    }

    @Test void refusesPastDatesAndInvertedTimes() {
        assertThrows(BusinessRuleException.class,
                () -> service.create(request(1, LocalDateTime.of(2026, 11, 30, 10, 0), 30)));
        assertThrows(BusinessRuleException.class, () -> service.create(request(1, TEN, -30)));
    }
}
