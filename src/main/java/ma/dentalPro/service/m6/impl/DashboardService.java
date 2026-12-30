package ma.dentalPro.service.m6.impl;
import ma.dentalPro.repository.mySql.m6.DashboardRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.service.security.authentication.api.AuthService;

public final class DashboardService {
    public record Result(LocalDate debut, LocalDate fin, BigDecimal charges) {}
    private final DashboardRepository repository;
    private final AuthService auth;
    public DashboardService(DashboardRepository repository, AuthService auth) { this.repository = repository; this.auth = auth; }
    public Result consulter(LocalDate debut, LocalDate fin) {
        var user = auth.getCurrentPrincipal();
        if (user == null || (user.role() != RoleType.MEDECIN && user.role() != RoleType.SECRETAIRE)) throw new SecurityException("Tableau de bord réservé au médecin et à la secrétaire connectés.");
        if (debut == null || fin == null || debut.isAfter(fin)) throw new IllegalArgumentException("La période est invalide.");
        // La secrétaire n'a pas accès aux charges ou au solde global.
        return new Result(debut, fin, user.role() == RoleType.MEDECIN ? repository.totalCharges(debut, fin) : null);
    }
}
