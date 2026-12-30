package ma.dentalPro.ui.modules.analytics.controller;

import static ma.dentalPro.ui.modules.clinical.controller.Privileges.ANALYTICS_READ;

import java.nio.file.Path;
import java.time.LocalDate;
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
import ma.dentalPro.ui.modules.clinical.controller.Privileges;

/**
 * Statistics are for people with ANALYTICS_READ. A doctor only ever sees the figures of their own
 * consultations, whatever filter the screen sends; the administrator sees the clinic or one chosen doctor.
 */
public class AnalyticsController {
    private final AnalyticsService service;

    public AnalyticsController(AnalyticsService service) { this.service = service; }

    public RevenueReport revenue(LocalDate from, LocalDate to, Long doctorId, UserPrincipal user) {
        return service.revenue(from, to, scope(user, doctorId));
    }

    public List<DoctorRevenue> revenueByDoctor(LocalDate from, LocalDate to, Long doctorId, UserPrincipal user) {
        return service.revenueByDoctor(from, to, scope(user, doctorId));
    }

    public List<ProcedureRevenue> topProcedures(LocalDate from, LocalDate to, Long doctorId, UserPrincipal user) {
        return service.topProcedures(from, to, scope(user, doctorId), 10);
    }

    public ActivityReport activity(LocalDate from, LocalDate to, Long doctorId, UserPrincipal user) {
        return service.activity(from, to, scope(user, doctorId));
    }

    public void exportRevenueCsv(LocalDate from, LocalDate to, Long doctorId, Path path, UserPrincipal user) {
        service.exportRevenueCsv(from, to, scope(user, doctorId), path);
    }

    /** The doctors the user may filter on: everyone for the administrator, only themselves for a doctor. */
    public List<Choice> doctors(UserPrincipal user) {
        var own = scope(user, null);
        return service.doctors().stream().filter(d -> own == null || own.equals(d.id())).toList();
    }

    /** True when the screen must not offer a choice of doctor. */
    public boolean isRestrictedToOwnFigures(UserPrincipal user) {
        return user != null && user.role() == RoleType.MEDECIN;
    }

    /** Checks the privilege and returns the doctor the figures are limited to, or null for the whole clinic. */
    private Long scope(UserPrincipal user, Long requestedDoctorId) {
        if (!Privileges.has(user, ANALYTICS_READ))
            throw new BusinessRuleException("Vous n'avez pas le droit d'effectuer cette action.");
        return isRestrictedToOwnFigures(user) ? user.id() : requestedDoctorId;
    }
}
