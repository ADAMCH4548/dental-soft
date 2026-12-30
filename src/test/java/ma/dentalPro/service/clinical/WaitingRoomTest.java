package ma.dentalPro.service.clinical;

import java.awt.Component;
import java.awt.Container;
import java.util.stream.Stream;
import javax.swing.*;
import ma.dentalPro.ui.modules.clinical.view.*;
import ma.dentalPro.ui.view.palette.layout.AppSidebar;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.appointment.request.AppointmentRequest;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.repository.mySql.clinical.*;
import ma.dentalPro.service.clinical.impl.*;
import ma.dentalPro.service.shared.exception.BusinessRuleException;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;
import ma.dentalPro.testsupport.AppTestDb;
import ma.dentalPro.ui.modules.clinical.controller.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class WaitingRoomTest {
    private AppTestDb db;
    private WaitingRoomController room;
    private AppointmentServiceImpl appointments;
    private ConsultationController consultations;
    private final UserPrincipal doctor = user(2, RoleType.MEDECIN);
    private final UserPrincipal other = user(42, RoleType.MEDECIN);
    private final UserPrincipal desk = user(3, RoleType.SECRETAIRE);

    private static UserPrincipal user(long id, RoleType role) {
        var rights = new java.util.ArrayList<>(List.of("APPOINTMENT_READ", "APPOINTMENT_MANAGE", "CONSULTATION_READ"));
        if (role == RoleType.MEDECIN) rights.add("CONSULTATION_MANAGE");
        return new UserPrincipal(id, "Test", null, null, role, null, rights, null, null);
    }

    @BeforeEach void setup() throws Exception {
        db = new AppTestDb();
        var tx = new JdbcTransactionManager(db.connection);
        var refs = new ReferenceRepoImpl(db.connection);
        var repo = new AppointmentRepoImpl(db.connection);
        var service = new ConsultationServiceImpl(new ConsultationRepoImpl(db.connection), repo,
                new ProcedureRepoImpl(db.connection), refs, tx);
        consultations = new ConsultationController(service);
        room = new WaitingRoomController(new WaitingRoomService(
                new WaitingRoomRepo(db.connection), repo, refs, service, tx));
        var zone = ZoneId.systemDefault();
        appointments = new AppointmentServiceImpl(repo, refs, tx,
                Clock.fixed(LocalDate.now().minusDays(1).atStartOfDay(zone).toInstant(), zone));
    }

    @AfterEach void close() throws Exception { db.close(); }

    private long book(LocalDate day) {
        var at = day.atTime(10, 0);
        return appointments.create(new AppointmentRequest(1L, 2L, at, at.plusMinutes(30), "Contrôle", null)).id();
    }

    @Test void arrivalAndCallSurviveConsultationUntilAcknowledged() {
        long appointment = book(LocalDate.now());
        room.arrive(appointment, desk);
        var entry = room.queue(doctor).getFirst();
        assertThrows(BusinessRuleException.class, () -> appointments.cancel(appointment));
        assertThrows(BusinessRuleException.class, () -> room.arrive(appointment, desk));
        room.call(entry.id(), doctor);
        room.call(entry.id(), doctor);
        assertEquals(1, room.calls(desk).size());
        var visit = room.start(entry.id(), doctor);
        assertEquals(appointment, visit.appointmentId());
        assertTrue(room.queue(desk).isEmpty());
        assertFalse(room.calls(desk).getFirst().active());
        assertThrows(BusinessRuleException.class, () -> room.start(entry.id(), doctor));
        assertThrows(BusinessRuleException.class, () -> room.arrive(appointment, desk));
        room.acknowledge(entry.id(), desk);
        assertTrue(room.calls(desk).isEmpty());
        assertTrue(consultations.findByPatient(1, doctor).stream().anyMatch(c -> c.id().equals(visit.id())));
        consultations.startWalkIn(2L, "Contrôle", doctor);
        var second = consultations.findByPatient(2, doctor);
        assertFalse(second.isEmpty());
        assertTrue(second.stream().allMatch(c -> c.patientId() == 2 && !c.id().equals(visit.id())));
    }

    @Test void walkInsAreOrderedAndScopedByDoctor() {
        room.walkIn(2L, 2L, "Douleur", desk);
        room.walkIn(1L, 2L, "Contrôle", desk);
        assertEquals(2, room.queue(doctor).getFirst().patientId());
        assertTrue(room.queue(other).isEmpty());
        long id = room.queue(desk).getFirst().id();
        assertThrows(BusinessRuleException.class, () -> room.call(id, desk));
        assertThrows(BusinessRuleException.class, () -> room.start(id, desk));
        assertThrows(BusinessRuleException.class, () -> room.start(id, other));
        assertThrows(BusinessRuleException.class, () -> room.call(id, other));
        assertThrows(BusinessRuleException.class, () -> room.startFromRecord(2L, null, other));
        assertThrows(BusinessRuleException.class, () -> room.walkIn(2L, 2L, null, desk));
        room.call(id, doctor);
        room.acknowledge(id, desk);
        assertTrue(room.queue(doctor).getFirst().acknowledged());
        var visit = room.startFromRecord(2L, null, doctor);
        assertNull(visit.appointmentId());
        assertEquals("Douleur", visit.reason());
        assertTrue(room.calls(desk).isEmpty());
        assertEquals(1, room.queue(desk).size());
    }

    @Test void removalClearsCallsAndAllowsAnotherArrival() {
        long appointment = book(LocalDate.now());
        room.arrive(appointment, desk);
        long id = room.queue(desk).getFirst().id();
        room.call(id, doctor);
        room.remove(id, desk);
        assertTrue(room.calls(desk).isEmpty());
        room.arrive(appointment, desk);
        assertNull(room.queue(doctor).getFirst().calledAt());
        assertEquals(appointment, room.startFromRecord(1, null, doctor).appointmentId());
    }

    private static Stream<Component> components(Component c) {
        if (!(c instanceof Container parent)) return Stream.of(c);
        return Stream.concat(Stream.of(c), java.util.Arrays.stream(parent.getComponents())
                .flatMap(WaitingRoomTest::components));
    }

    private static List<String> buttons(Component c) {
        return components(c).filter(JButton.class::isInstance).map(b -> ((JButton) b).getText()).toList();
    }

    @Test void swingShowsTheRightActionsAndCallsTheSelectedPatient() throws Exception {
        room.walkIn(1L, 2L, "Contrôle", desk);
        SwingUtilities.invokeAndWait(() -> {
            var schedule = new AppointmentController(appointments);
            var reception = new WaitingRoomView(room, schedule, consultations, desk, true, () -> {});
            var clinical = new WaitingRoomView(room, schedule, consultations, doctor, false, () -> {});
            assertFalse(buttons(reception).contains("Démarrer la consultation"));
            assertTrue(buttons(reception).contains("Arrivée sur RDV"));
            assertTrue(buttons(clinical).contains("Démarrer la consultation"));
            var menu = buttons(new AppSidebar(page -> {}, false, false, true, doctor.privileges()));
            assertFalse(menu.contains("Consultations"));
            assertTrue(menu.contains("Salle d’attente"));
            var table = (JTable) components(clinical).filter(JTable.class::isInstance).findFirst().orElseThrow();
            table.setRowSelectionInterval(0, 0);
            components(clinical).filter(c -> c instanceof JButton b && "Appeler le patient".equals(b.getText()))
                    .map(JButton.class::cast).findFirst().orElseThrow().doClick();
            assertEquals(1, room.calls(desk).getFirst().patientId());
        });
    }

    @Test void refusesFutureAndCancelledAppointments() {
        long future = book(LocalDate.now().plusDays(1));
        assertThrows(BusinessRuleException.class, () -> room.arrive(future, desk));
        long cancelled = book(LocalDate.now());
        appointments.cancel(cancelled);
        assertThrows(BusinessRuleException.class, () -> room.arrive(cancelled, desk));
        assertTrue(room.queue(desk).isEmpty());
    }
}
