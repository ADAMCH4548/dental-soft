package ma.dentalPro.ui.modules.analytics;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import ma.dentalPro.domain.analytics.DoctorRevenue;
import ma.dentalPro.domain.analytics.ProcedureRevenue;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.analytics.response.ActivityReport;
import ma.dentalPro.dto.analytics.response.RevenueReport;
import ma.dentalPro.dto.reference.Choice;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.analytics.api.AnalyticsService;
import ma.dentalPro.service.shared.exception.BusinessRuleException;
import ma.dentalPro.ui.modules.analytics.controller.AnalyticsController;
import org.junit.jupiter.api.Test;

class AnalyticsControllerTest {
    private static final LocalDate FROM = LocalDate.of(2026, 12, 1), TO = LocalDate.of(2026, 12, 31);

    /** Records the doctor filter it receives; its reports are empty. */
    private static final class RecordingService implements AnalyticsService {
        Long doctorId = -1L;
        int calls;

        @Override public RevenueReport revenue(LocalDate from, LocalDate to, Long doctorId) {
            return seen(doctorId);
        }
        @Override public List<DoctorRevenue> revenueByDoctor(LocalDate from, LocalDate to, Long doctorId) {
            seen(doctorId);
            return List.of();
        }
        @Override public List<ProcedureRevenue> topProcedures(LocalDate from, LocalDate to, Long doctorId, int limit) {
            seen(doctorId);
            return List.of();
        }
        @Override public ActivityReport activity(LocalDate from, LocalDate to, Long doctorId) {
            seen(doctorId);
            return null;
        }
        @Override public void exportRevenueCsv(LocalDate from, LocalDate to, Long doctorId, Path path) {
            seen(doctorId);
        }
        @Override public List<Choice> doctors() {
            calls++;
            return List.of(new Choice(2L, "Dr A"), new Choice(3L, "Dr B"));
        }
        private RevenueReport seen(Long doctorId) {
            this.doctorId = doctorId;
            calls++;
            return null;
        }
    }

    private final RecordingService service = new RecordingService();
    private final AnalyticsController controller = new AnalyticsController(service);

    private static UserPrincipal user(long id, RoleType role, String... privileges) {
        return new UserPrincipal(id, "Nom", "mail@x.ma", "login", role, null, List.of(privileges),
                LocalDateTime.now(), LocalDateTime.now());
    }

    private final UserPrincipal admin = user(1, RoleType.ADMIN, "ANALYTICS_READ");
    private final UserPrincipal doctor = user(2, RoleType.MEDECIN, "ANALYTICS_READ");
    private final UserPrincipal secretary = user(4, RoleType.SECRETAIRE, "INVOICE_READ");

    @Test void withoutThePrivilegeNothingIsCalled() {
        assertThrows(BusinessRuleException.class, () -> controller.revenue(FROM, TO, null, secretary));
        assertThrows(BusinessRuleException.class, () -> controller.revenueByDoctor(FROM, TO, null, secretary));
        assertThrows(BusinessRuleException.class, () -> controller.topProcedures(FROM, TO, null, secretary));
        assertThrows(BusinessRuleException.class, () -> controller.activity(FROM, TO, null, secretary));
        assertThrows(BusinessRuleException.class, () -> controller.exportRevenueCsv(FROM, TO, null, Path.of("x.csv"), secretary));
        assertThrows(BusinessRuleException.class, () -> controller.doctors(secretary));
        assertThrows(BusinessRuleException.class, () -> controller.revenue(FROM, TO, null, null));
        assertEquals(0, service.calls);
    }

    @Test void aDoctorAlwaysGetsTheirOwnFiguresWhateverTheyAsk() {
        controller.revenue(FROM, TO, 3L, doctor);
        assertEquals(2L, service.doctorId);
        controller.revenue(FROM, TO, null, doctor);
        assertEquals(2L, service.doctorId);
        controller.topProcedures(FROM, TO, 3L, doctor);
        assertEquals(2L, service.doctorId);
        controller.activity(FROM, TO, 3L, doctor);
        assertEquals(2L, service.doctorId);
        controller.exportRevenueCsv(FROM, TO, 3L, Path.of("x.csv"), doctor);
        assertEquals(2L, service.doctorId);
    }

    @Test void aDoctorIsNotOfferedTheOtherDoctors() {
        assertEquals(List.of(new Choice(2L, "Dr A")), controller.doctors(doctor));
        assertTrue(controller.isRestrictedToOwnFigures(doctor));
    }

    @Test void theAdministratorSeesTheWholeClinicOrTheDoctorTheyPick() {
        controller.revenue(FROM, TO, null, admin);
        assertNull(service.doctorId);
        controller.revenue(FROM, TO, 3L, admin);
        assertEquals(3L, service.doctorId);
        assertEquals(2, controller.doctors(admin).size());
        assertFalse(controller.isRestrictedToOwnFigures(admin));
    }
}
