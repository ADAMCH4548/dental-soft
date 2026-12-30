package ma.dentalPro.repository.mySql.security;

import ma.dentalPro.domain.account.Account;
import ma.dentalPro.domain.account.NewAccount;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.repository.api.security.AccountRepo;
import ma.dentalPro.repository.jdbc.Jdbc;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class AccountRepoImpl implements AccountRepo {
    private static final String SELECT = """
            SELECT u.id_utilisateur, u.nom, u.prenom, u.login, u.email, r.type, s.actif
            FROM utilisateurs u
            JOIN utilisateur_roles ur ON ur.id_utilisateur = u.id_utilisateur
            JOIN roles r ON r.id_role = ur.id_role
            LEFT JOIN staff s ON s.id_utilisateur = u.id_utilisateur
            """;

    private final Connection connection;

    public AccountRepoImpl(Connection connection) { this.connection = connection; }

    @Override public List<Account> findAll() {
        return Jdbc.query(connection, AccountRepoImpl::map, SELECT + "ORDER BY u.nom, u.prenom");
    }

    @Override public Optional<Account> findById(Long id) {
        return Jdbc.query(connection, AccountRepoImpl::map, SELECT + "WHERE u.id_utilisateur = ?", id)
                .stream().findFirst();
    }

    @Override public boolean loginOrEmailExists(String login, String email) {
        return !Jdbc.query(connection, rs -> rs.getLong(1),
                "SELECT id_utilisateur FROM utilisateurs WHERE LOWER(login) = LOWER(?) OR LOWER(email) = LOWER(?)",
                login, email).isEmpty();
    }

    @Override public boolean orderNumberExists(String orderNumber) {
        return !Jdbc.query(connection, rs -> rs.getLong(1),
                "SELECT id_utilisateur FROM medecins WHERE numero_ordre = ?", orderNumber).isEmpty();
    }

    @Override public void insert(NewAccount a, String passwordHash) {
        var id = Jdbc.insert(connection,
                "INSERT INTO utilisateurs (nom, prenom, email, login, mot_de_passe) "
                        + "VALUES (?, ?, ?, ?, ?)",
                a.nom(), a.prenom(), a.email(), a.login(), passwordHash);
        Jdbc.update(connection, "INSERT INTO utilisateur_roles (id_utilisateur, id_role) "
                + "SELECT ?, id_role FROM roles WHERE type = ?", id, a.role().name());
        if (a.role() == RoleType.ADMIN) {
            Jdbc.update(connection,
                    "INSERT INTO administrateurs (id_utilisateur, niveau_acces) VALUES (?, 'ADMIN')", id);
            return;
        }
        var doctor = a.role() == RoleType.MEDECIN;
        Jdbc.update(connection, "INSERT INTO staff (id_utilisateur, matricule, fonction, actif) VALUES (?, ?, ?, TRUE)",
                id, String.format("%s-%04d", doctor ? "MED" : "SEC", id), doctor ? "Médecin dentiste" : "Secrétaire");
        if (doctor) {
            Jdbc.update(connection, "INSERT INTO medecins (id_utilisateur, specialite, numero_ordre) VALUES (?, ?, ?)",
                    id, a.speciality(), a.orderNumber());
        } else {
            Jdbc.update(connection, "INSERT INTO secretaires (id_utilisateur, poste) VALUES (?, 'Secrétaire')", id);
        }
    }

    @Override public void updatePassword(Long id, String passwordHash) {
        Jdbc.update(connection, "UPDATE utilisateurs SET mot_de_passe = ? WHERE id_utilisateur = ?", passwordHash, id);
    }

    @Override public boolean emailUsedByOther(String email, Long id) {
        return !Jdbc.query(connection, rs -> rs.getLong(1),
                "SELECT id_utilisateur FROM utilisateurs WHERE LOWER(email) = LOWER(?) AND id_utilisateur <> ?",
                email, id).isEmpty();
    }

    @Override public void updateIdentity(Long id, String nom, String prenom, String email) {
        Jdbc.update(connection, "UPDATE utilisateurs SET nom = ?, prenom = ?, email = ? WHERE id_utilisateur = ?",
                nom, prenom, email, id);
    }

    @Override public void setActive(Long id, boolean active) {
        Jdbc.update(connection, "UPDATE staff SET actif = ? WHERE id_utilisateur = ?", active, id);
    }

    private static Account map(ResultSet rs) throws SQLException {
        var active = rs.getBoolean("actif");
        if (rs.wasNull()) active = true;   // administrators have no staff row
        return new Account(rs.getLong("id_utilisateur"), rs.getString("nom"), rs.getString("prenom"),
                rs.getString("login"), rs.getString("email"), RoleType.valueOf(rs.getString("type")), active);
    }
}
