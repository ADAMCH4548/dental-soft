package ma.dentalPro.repository.mySql.invoice;

import ma.dentalPro.domain.invoice.BillableConsultation;
import ma.dentalPro.domain.invoice.InvoiceCalculator;
import ma.dentalPro.domain.invoice.InvoiceLine;
import ma.dentalPro.repository.api.invoice.BillableConsultationRepo;
import ma.dentalPro.repository.jdbc.JdbcUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** JDBC/MySQL implementation: reads consultation and consultation_procedure. */
public class BillableConsultationRepoImpl implements BillableConsultationRepo {

    private final Connection connection;

    public BillableConsultationRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public Optional<BillableConsultation> findByIdForUpdate(Long consultationId) {
        if (consultationId == null) return Optional.empty();

        try {
            var status = lockAndReadStatus(consultationId);

            if (status == null) return Optional.empty();

            return Optional.of(new BillableConsultation(
                    consultationId,
                    "VALIDATED".equals(status),
                    readProcedureLines(consultationId)));

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Error while reading the consultation to invoice", e);
        }
    }

    private String lockAndReadStatus(Long consultationId) throws SQLException {
        var sql = "SELECT status FROM consultation WHERE id = ? FOR UPDATE";

        try (var statement = JdbcUtil.prepareStatement(
                connection, sql, false, consultationId);
             var resultSet = statement.executeQuery()) {

            return resultSet.next() ? resultSet.getString("status") : null;
        }
    }

    private List<InvoiceLine> readProcedureLines(Long consultationId)
            throws SQLException {

        var sql = """
                SELECT id, procedure_label, quantity, applied_price
                FROM consultation_procedure
                WHERE consultation_id = ?
                ORDER BY id
                """;

        var lines = new ArrayList<InvoiceLine>();

        try (var statement = JdbcUtil.prepareStatement(
                connection, sql, false, consultationId);
             var resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                lines.add(InvoiceCalculator.buildLine(
                        resultSet.getLong("id"),
                        resultSet.getString("procedure_label"),
                        resultSet.getInt("quantity"),
                        resultSet.getBigDecimal("applied_price")));
            }
        }

        return lines;
    }
}
