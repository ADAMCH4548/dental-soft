package ma.dentalPro.repository.mySql.m6;
import ma.dentalPro.domain.m6.Charge;

import java.sql.Connection;
import java.sql.Date;
import java.sql.SQLException;

public final class ChargeRepository {
    private final Connection connection;
    public ChargeRepository(Connection connection) { this.connection = connection; }
    public void save(Charge charge) {
        try (var statement = connection.prepareStatement("INSERT INTO charges (titre, date_charge, montant, description, auteur_id) VALUES (?, ?, ?, ?, ?)")) {
            statement.setString(1, charge.titre());
            statement.setDate(2, Date.valueOf(charge.date()));
            statement.setBigDecimal(3, charge.montant());
            statement.setString(4, charge.description());
            statement.setLong(5, charge.auteurId());
            statement.executeUpdate();
        } catch (SQLException e) { throw new IllegalStateException("Impossible d’enregistrer la charge. Vérifiez la connexion et la migration SQL.", e); }
    }
}
