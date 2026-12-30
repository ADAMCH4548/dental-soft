package ma.dentalPro.service.admin;

import ma.dentalPro.service.security.authentication.impl.PasswordPolicy;
import ma.dentalPro.domain.account.Account;
import ma.dentalPro.domain.account.NewAccount;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.account.mapper.AccountDtoMapper;
import ma.dentalPro.dto.account.request.NewAccountRequest;
import ma.dentalPro.dto.account.response.AccountDto;
import ma.dentalPro.repository.api.security.AccountRepo;
import ma.dentalPro.service.security.authentication.api.PasswordEncoder;
import ma.dentalPro.service.shared.exception.BusinessRuleException;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;
import java.util.List;

/** Account administration. The role is chosen at creation and does not change afterwards. */
public class AccountService {
    private final AccountRepo accounts;
    private final PasswordEncoder encoder;
    private final JdbcTransactionManager tx;

    public AccountService(AccountRepo accounts, PasswordEncoder encoder, JdbcTransactionManager tx) {
        this.accounts = accounts;
        this.encoder = encoder;
        this.tx = tx;
    }

    public List<AccountDto> findAll() { return AccountDtoMapper.toDtos(accounts.findAll()); }

    public void create(NewAccountRequest a) {
        var nom = required(a.nom(), "Le nom");
        var prenom = required(a.prenom(), "Le prénom");
        var login = required(a.login(), "Le login");
        var email = validEmail(a.email());
        if (a.role() == null) throw new BusinessRuleException("Choisissez un rôle.");
        checkPassword(a.password());
        var doctor = a.role() == RoleType.MEDECIN;
        var speciality = doctor ? required(a.speciality(), "La spécialité") : null;
        var order = doctor ? required(a.orderNumber(), "Le numéro d'ordre") : null;
        tx.execute(() -> {
            if (accounts.loginOrEmailExists(login, email))
                throw new BusinessRuleException("Ce login ou cet email est déjà utilisé.");
            if (doctor && accounts.orderNumberExists(order))
                throw new BusinessRuleException("Ce numéro d'ordre est déjà utilisé.");
            accounts.insert(new NewAccount(nom, prenom, email, login, null, a.role(), speciality, order),
                    encoder.encode(a.password()));
            return null;
        });
    }

    public void update(Long id, String nom, String prenom, String email) {
        var newNom = required(nom, "Le nom");
        var newPrenom = required(prenom, "Le prénom");
        var newEmail = validEmail(email);
        tx.execute(() -> {
            if (require(id).role() == RoleType.ADMIN)
                throw new BusinessRuleException("Seuls les comptes du personnel sont modifiables ici.");
            if (accounts.emailUsedByOther(newEmail, id))
                throw new BusinessRuleException("Cet email est déjà utilisé.");
            accounts.updateIdentity(id, newNom, newPrenom, newEmail);
            return null;
        });
    }

    private static String validEmail(String value) {
        var email = required(value, "L'email");
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))
            throw new BusinessRuleException("Adresse email invalide.");
        return email;
    }

    public void resetPassword(Long id, String password) {
        checkPassword(password);
        require(id);
        accounts.updatePassword(id, encoder.encode(password));
    }

    public void setActive(Long id, boolean active) {
        if (require(id).role() == RoleType.ADMIN)
            throw new BusinessRuleException("Un compte administrateur ne peut pas être désactivé.");
        accounts.setActive(id, active);
    }

    private Account require(Long id) {
        return accounts.findById(id).orElseThrow(() -> new BusinessRuleException("Compte introuvable."));
    }

    private static void checkPassword(String password) {
        if (!PasswordPolicy.accepts(password)) throw new BusinessRuleException(PasswordPolicy.MESSAGE);
    }

    private static String required(String value, String label) {
        if (value == null || value.isBlank()) throw new BusinessRuleException(label + " est obligatoire.");
        return value.trim();
    }
}
