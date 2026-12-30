package ma.dentalPro.ui.modules.clinical.controller;

import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.shared.exception.BusinessRuleException;

public final class Privileges {
    public static final String APPOINTMENT_READ = "APPOINTMENT_READ";
    public static final String APPOINTMENT_MANAGE = "APPOINTMENT_MANAGE";
    public static final String CONSULTATION_READ = "CONSULTATION_READ";
    public static final String CONSULTATION_MANAGE = "CONSULTATION_MANAGE";
    public static final String CATALOG_MANAGE = "CATALOG_MANAGE";
    public static final String ANALYTICS_READ = "ANALYTICS_READ";

    private Privileges() {}

    public static boolean has(UserPrincipal user, String privilege) {
        return user != null && user.privileges() != null && user.privileges().contains(privilege);
    }

    static void require(UserPrincipal user, String privilege) {
        if (!has(user, privilege)) throw new BusinessRuleException("Vous n'avez pas le droit d'effectuer cette action.");
    }
}
