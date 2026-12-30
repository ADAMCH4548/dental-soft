package ma.dentalPro.testsupport;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.UUID;

/**
 * In-memory H2 database built from the real db/schema.sql (demo data included).
 * Only the statements that select the MySQL database are skipped.
 */
public final class AppTestDb implements AutoCloseable {
    public final Connection connection;

    public AppTestDb() throws SQLException, IOException {
        connection = DriverManager.getConnection(
                "jdbc:h2:mem:app-" + UUID.randomUUID() + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;NON_KEYWORDS=VALUE");
        try (var input = AppTestDb.class.getResourceAsStream("/db/schema.sql")) {
            var script = new String(input.readAllBytes(), StandardCharsets.UTF_8)
                    .replaceAll("(?m)^\\s*--.*$", "").replaceAll("(?m)\\s--\\s[^'\\n]*$", "");
            for (var sql : script.split(";\\s*\\R")) {
                var text = sql.strip();
                if (text.isEmpty() || text.startsWith("CREATE SCHEMA") || text.startsWith("USE ")
                        || text.startsWith("SET NAMES")) continue;
                try (var statement = connection.createStatement()) {
                    statement.execute(text);
                }
            }
        }
        // The demo rows carry explicit ids: move the H2 sequences past them.
        restart("appointment", "id");
        restart("procedure_catalog", "id");
        restart("dossiers_medicaux", "id_dossier");
        restart("utilisateurs", "id_utilisateur");
        restart("privileges", "id_privilege");
    }

    private void restart(String table, String column) throws SQLException {
        try (var statement = connection.createStatement()) {
            statement.execute("ALTER TABLE " + table + " ALTER COLUMN " + column + " RESTART WITH 100");
        }
    }

    @Override public void close() throws SQLException { connection.close(); }
}
