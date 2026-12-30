package ma.dentalPro.repository.mySql.clinical;

import ma.dentalPro.domain.consultation.ProcedureItem;
import ma.dentalPro.repository.api.clinical.ProcedureRepo;
import ma.dentalPro.repository.jdbc.Jdbc;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class ProcedureRepoImpl implements ProcedureRepo {
    private final Connection connection;

    public ProcedureRepoImpl(Connection connection) { this.connection = connection; }

    @Override public List<ProcedureItem> findAll() {
        return Jdbc.query(connection, ProcedureRepoImpl::map, "SELECT * FROM procedure_catalog ORDER BY label");
    }

    @Override public Optional<ProcedureItem> findById(Long id) {
        return Jdbc.query(connection, ProcedureRepoImpl::map, "SELECT * FROM procedure_catalog WHERE id = ?", id)
                .stream().findFirst();
    }

    @Override public boolean labelExists(String label, Long excludedId) {
        return !Jdbc.query(connection, rs -> rs.getLong(1),
                "SELECT id FROM procedure_catalog WHERE LOWER(label) = LOWER(?) AND id <> ?",
                label, excludedId == null ? 0L : excludedId).isEmpty();
    }

    @Override public void save(ProcedureItem p) {
        if (p.id() == null) {
            Jdbc.insert(connection,
                    "INSERT INTO procedure_catalog (label, description, reference_price, active) VALUES (?, ?, ?, ?)",
                    p.label(), p.description(), p.price(), p.active());
        } else {
            Jdbc.update(connection,
                    "UPDATE procedure_catalog SET label = ?, description = ?, reference_price = ?, active = ? WHERE id = ?",
                    p.label(), p.description(), p.price(), p.active(), p.id());
        }
    }

    private static ProcedureItem map(ResultSet rs) throws SQLException {
        return new ProcedureItem(rs.getLong("id"), rs.getString("label"), rs.getString("description"),
                rs.getBigDecimal("reference_price"), rs.getBoolean("active"));
    }
}
