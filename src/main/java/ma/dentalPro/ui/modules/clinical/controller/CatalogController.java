package ma.dentalPro.ui.modules.clinical.controller;

import java.util.List;
import ma.dentalPro.dto.consultation.request.ProcedureRequest;
import ma.dentalPro.dto.consultation.response.ProcedureDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.clinical.CatalogService;
import ma.dentalPro.service.shared.exception.BusinessRuleException;

public class CatalogController {
    private final CatalogService service;

    public CatalogController(CatalogService service) { this.service = service; }

    public static boolean canManage(UserPrincipal user) {
        return user != null && user.privileges().contains("CATALOG_MANAGE");
    }

    private static void requireAccess(UserPrincipal user) {
        if (!canManage(user)) throw new BusinessRuleException("Accès au catalogue refusé.");
    }

    public List<ProcedureDto> procedures(UserPrincipal user) {
        requireAccess(user);
        return service.procedures();
    }

    public void saveProcedure(ProcedureRequest request, UserPrincipal user) {
        requireAccess(user);
        service.saveProcedure(request);
    }
}
