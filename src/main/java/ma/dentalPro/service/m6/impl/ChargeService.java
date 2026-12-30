package ma.dentalPro.service.m6.impl;
import ma.dentalPro.domain.m6.Charge;
import ma.dentalPro.repository.mySql.m6.ChargeRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.service.security.authentication.api.AuthService;

public final class ChargeService {
    private final ChargeRepository repository;
    private final AuthService auth;
    public ChargeService(ChargeRepository repository, AuthService auth) { this.repository = repository; this.auth = auth; }
    public void enregistrer(String titre, LocalDate date, BigDecimal montant, String description) {
        var user = auth.getCurrentPrincipal();
        if (user == null || user.role() != RoleType.MEDECIN || user.id() == null) throw new SecurityException("Seul un médecin connecté peut enregistrer une charge.");
        if (titre == null || titre.isBlank() || titre.trim().length() > 150) throw new IllegalArgumentException("Le titre est obligatoire (150 caractères maximum).");
        if (date == null) throw new IllegalArgumentException("La date est obligatoire.");
        if (montant == null || montant.signum() <= 0 || montant.scale() > 2 || montant.precision() - montant.scale() > 10) throw new IllegalArgumentException("Le montant doit être positif, avec au plus deux décimales et dix chiffres entiers.");
        repository.save(new Charge(titre.trim(), date, montant, description == null || description.isBlank() ? null : description.trim(), user.id()));
    }
}
