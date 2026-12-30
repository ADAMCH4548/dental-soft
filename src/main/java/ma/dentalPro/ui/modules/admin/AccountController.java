package ma.dentalPro.ui.modules.admin;

import ma.dentalPro.dto.account.request.NewAccountRequest;
import ma.dentalPro.dto.account.response.AccountDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.admin.AccountService;
import ma.dentalPro.service.shared.exception.BusinessRuleException;
import java.util.List;

public class AccountController {
    private final AccountService service;

    public AccountController(AccountService service) { this.service = service; }

    public List<AccountDto> findAll(UserPrincipal u) { require(u); return service.findAll(); }

    public void create(NewAccountRequest account, UserPrincipal u) { require(u); service.create(account); }

    public void update(Long id, String nom, String prenom, String email, UserPrincipal u) {
        require(u);
        service.update(id, nom, prenom, email);
    }
    public void resetPassword(Long id, String password, UserPrincipal u) { require(u); service.resetPassword(id, password); }

    public void setActive(Long id, boolean active, UserPrincipal u) { require(u); service.setActive(id, active); }

    private static void require(UserPrincipal user) {
        if (user == null || !user.privileges().contains("USER_MANAGE"))
            throw new BusinessRuleException("Réservé à l'administrateur.");
    }
}
