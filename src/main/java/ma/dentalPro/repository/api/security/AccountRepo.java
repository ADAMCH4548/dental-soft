package ma.dentalPro.repository.api.security;

import ma.dentalPro.domain.account.Account;
import ma.dentalPro.domain.account.NewAccount;
import java.util.List;
import java.util.Optional;

public interface AccountRepo {
    List<Account> findAll();
    Optional<Account> findById(Long id);
    boolean loginOrEmailExists(String login, String email);
    boolean orderNumberExists(String orderNumber);
    void insert(NewAccount account, String passwordHash);
    void updatePassword(Long id, String passwordHash);
    boolean emailUsedByOther(String email, Long id);
    void updateIdentity(Long id, String nom, String prenom, String email);
    void setActive(Long id, boolean active);
}
