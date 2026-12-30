package ma.dentalPro.ui.modules.admin;

import ma.dentalPro.dto.clinic.ClinicInfo;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.admin.ClinicService;
import ma.dentalPro.service.shared.exception.BusinessRuleException;

public class ClinicController {
    private final ClinicService service;

    public ClinicController(ClinicService service) { this.service = service; }

    public ClinicInfo get(UserPrincipal u) { require(u); return service.get(); }

    public void save(ClinicInfo info, UserPrincipal u) { require(u); service.save(info); }

    private static void require(UserPrincipal user) {
        if (user == null || !user.privileges().contains("USER_MANAGE"))
            throw new BusinessRuleException("Réservé à l'administrateur.");
    }
}
