package ma.dentalPro.repository.mySql.invoice;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

/**
 * Throwaway in-memory H2 database with the reduced test schema, plus helpers
 * to insert fixtures. Its single Connection is shared with the repository
 * under test, exactly like ApplicationContext does in production.
 */
final class InvoiceTestDb implements AutoCloseable {

    final Connection connection;
    private int sequence;

    InvoiceTestDb() throws SQLException, IOException {
        connection = DriverManager.getConnection(
                "jdbc:h2:mem:invoice-" + UUID.randomUUID());

        runScript("/db/test-schema.sql");
    }

    @Override
    public void close() throws SQLException {
        connection.close();
    }

    // --- fixtures ---------------------------------------------------------

    long newPatient() throws SQLException {
        return insert("INSERT INTO patients (nom) VALUES (?)",
                "Patient" + (++sequence));
    }

    long dossierOf(long patientId) throws SQLException {
        return insert("INSERT INTO dossiers_medicaux (id_patient) VALUES (?)",
                patientId);
    }

    long newDossier() throws SQLException {
        return dossierOf(newPatient());
    }

    long newConsultation(long dossierId, String status) throws SQLException {
        return insert("""
                INSERT INTO consultation (medical_record_id, doctor_id, status)
                VALUES (?, 2, ?)
                """, dossierId, status);
    }

    long validatedConsultation(long dossierId) throws SQLException {
        return newConsultation(dossierId, "VALIDATED");
    }

    long addProcedure(long consultationId, String label, int quantity, String price)
            throws SQLException {

        long catalogId = insert("""
                INSERT INTO procedure_catalog (label, reference_price)
                VALUES (?, ?)
                """, label + "-" + (++sequence), new BigDecimal(price));

        return insert("""
                INSERT INTO consultation_procedure
                    (consultation_id, procedure_id, procedure_label,
                     quantity, applied_price)
                VALUES (?, ?, ?, ?, ?)
                """, consultationId, catalogId, label, quantity,
                new BigDecimal(price));
    }

    // --- JDBC helpers -----------------------------------------------------

    long insert(String sql, Object... parameters) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {

            for (int i = 0; i < parameters.length; i++) {
                statement.setObject(i + 1, parameters[i]);
            }

            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    void execute(String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    int count(String table) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(
                     "SELECT COUNT(*) FROM " + table)) {

            rs.next();
            return rs.getInt(1);
        }
    }

    private void runScript(String resource) throws IOException, SQLException {
        String script;

        try (InputStream input = InvoiceTestDb.class.getResourceAsStream(resource)) {
            if (input == null) {
                throw new IOException("Missing test resource " + resource);
            }

            script = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }

        StringBuilder withoutComments = new StringBuilder();
        for (String line : script.split("\n")) {
            if (!line.trim().startsWith("--")) {
                withoutComments.append(line).append('\n');
            }
        }

        for (String sql : withoutComments.toString().split(";")) {
            if (!sql.isBlank()) {
                execute(sql);
            }
        }
    }
}
