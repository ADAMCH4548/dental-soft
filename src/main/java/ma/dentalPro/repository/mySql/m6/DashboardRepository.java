package ma.dentalPro.repository.mySql.m6;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;

/** Projection en lecture seule des charges réellement enregistrées. */
public final class DashboardRepository {
    private final Connection connection;
    public DashboardRepository(Connection connection) { this.connection = connection; }
    public BigDecimal totalCharges(LocalDate debut, LocalDate fin) {
        try (var statement = connection.prepareStatement("SELECT COALESCE(SUM(montant), 0) FROM charges WHERE date_charge >= ? AND date_charge <= ?")) {
            statement.setDate(1, Date.valueOf(debut));
            statement.setDate(2, Date.valueOf(fin));
            try (var rows = statement.executeQuery()) { rows.next(); return rows.getBigDecimal(1); }
        } catch (SQLException e) { throw new IllegalStateException("Lecture des charges impossible. Vérifiez la connexion et la table charges.", e); }
    }
}
