package ma.dentalPro.repository.mySql.invoice;

import ma.dentalPro.domain.enums.InvoiceStatus;
import ma.dentalPro.domain.invoice.Invoice;
import ma.dentalPro.domain.invoice.InvoiceLine;
import ma.dentalPro.domain.invoice.InvoicePdfData;
import ma.dentalPro.repository.api.invoice.InvoiceRepo;
import ma.dentalPro.repository.jdbc.JdbcUtil;
import ma.dentalPro.shared.RepositoryException;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** JDBC/MySQL implementation of the invoice repository. */
public class InvoiceRepoImpl implements InvoiceRepo {

    private static final String SELECT_INVOICE = """
            SELECT i.id, i.number, i.consultation_id, i.invoice_date,
                   i.total_amount, i.status, i.author_id, i.validated_at
            FROM invoice i
            """;

    private static final String SELECT_LINES = """
            SELECT id, invoice_id, consultation_procedure_id,
                   label, quantity, unit_price, line_amount
            FROM invoice_line
            """;

    private static final String NEWEST_FIRST =
            " ORDER BY i.invoice_date DESC, i.id DESC";

    /** Keeps IN (...) lists small when loading lines for many invoices. */
    private static final int LINE_BATCH_SIZE = 500;

    private final Connection connection;

    public InvoiceRepoImpl(Connection connection) {
        this.connection = connection;
    }

    // ------------------------------------------------------------------
    // Reads
    // ------------------------------------------------------------------

    @Override
    public Optional<Invoice> findById(Long id) {
        if (id == null) return Optional.empty();

        return first(find(SELECT_INVOICE + "WHERE i.id = ?", id));
    }

    @Override
    public Optional<Invoice> findByIdForUpdate(Long id) {
        if (id == null) return Optional.empty();

        return first(find(SELECT_INVOICE + "WHERE i.id = ? FOR UPDATE", id));
    }

    @Override
    public Optional<Invoice> findByNumber(String number) {
        if (number == null) return Optional.empty();

        return first(find(SELECT_INVOICE + "WHERE i.number = ?", number));
    }

    @Override
    public Optional<Invoice> findByConsultationId(Long consultationId) {
        if (consultationId == null) return Optional.empty();

        return first(find(
                SELECT_INVOICE + "WHERE i.consultation_id = ?", consultationId));
    }

    @Override
    public List<Invoice> findAll() {
        return find(SELECT_INVOICE + NEWEST_FIRST);
    }

    @Override
    public List<Invoice> findByDateRange(LocalDate start, LocalDate end) {
        var from = Timestamp.valueOf(start.atStartOfDay());
        var toExclusive = Timestamp.valueOf(end.plusDays(1).atStartOfDay());

        return find(
                SELECT_INVOICE
                        + "WHERE i.invoice_date >= ? AND i.invoice_date < ?"
                        + NEWEST_FIRST,
                from, toExclusive);
    }

    @Override
    public List<Invoice> findByPatientId(Long patientId) {
        if (patientId == null) return List.of();

        return find(
                SELECT_INVOICE
                        + "JOIN consultation c ON c.id = i.consultation_id "
                        + "JOIN dossiers_medicaux d "
                        + "  ON d.id_dossier = c.medical_record_id "
                        + "WHERE d.id_patient = ?"
                        + NEWEST_FIRST,
                patientId);
    }

    // ------------------------------------------------------------------
    // Writes
    // ------------------------------------------------------------------

    @Override
    public Invoice save(Invoice invoice) {
        if (invoice == null) {
            throw new RepositoryException("Invoice is required.");
        }

        try {
            var invoiceId = insertDraftRow(invoice);

            // The real number needs the generated id (never MAX(number)+1).
            updateNumber(invoiceId, invoice.getInvoiceDate().getYear());
            insertLines(invoiceId, invoice.getLines());

            return findById(invoiceId).orElseThrow(() ->
                    new RepositoryException(
                            "Saved invoice could not be read back: " + invoiceId));

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Error while saving the invoice", e);
        }
    }

    @Override
    public boolean markValidated(Long invoiceId, LocalDateTime validatedAt) {
        if (invoiceId == null || validatedAt == null) return false;

        var sql = """
                UPDATE invoice
                SET status = 'VALIDATED', validated_at = ?
                WHERE id = ? AND status = 'DRAFT'
                """;

        try (var statement = JdbcUtil.prepareStatement(connection, sql, false,
                Timestamp.valueOf(validatedAt), invoiceId)) {

            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Invoice validation", affectedRows);
            return affectedRows == 1;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Error while validating the invoice", e);
        }
    }

    private long insertDraftRow(Invoice invoice) throws SQLException {
        var sql = """
                INSERT INTO invoice
                    (number, consultation_id, invoice_date,
                     total_amount, status, author_id)
                VALUES (?, ?, ?, ?, 'DRAFT', ?)
                """;

        // "TMP-" + 36-char UUID = 40 chars = invoice.number length.
        var temporaryNumber = "TMP-" + UUID.randomUUID();

        try (var statement = JdbcUtil.prepareStatement(connection, sql, true,
                temporaryNumber,
                invoice.getConsultationId(),
                Timestamp.valueOf(invoice.getInvoiceDate()),
                invoice.getTotalAmount(),
                invoice.getAuthorId())) {

            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Invoice insert", affectedRows);

            try (var keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new RepositoryException(
                            "MySQL returned no id for the new invoice.");
                }

                return keys.getLong(1);
            }
        }
    }

    private void updateNumber(long invoiceId, int year) throws SQLException {
        var number = String.format(Locale.ROOT, "INV-%d-%06d", year, invoiceId);

        try (var statement = JdbcUtil.prepareStatement(connection,
                "UPDATE invoice SET number = ? WHERE id = ?", false,
                number, invoiceId)) {

            statement.executeUpdate();
        }
    }

    private void insertLines(long invoiceId, List<InvoiceLine> lines)
            throws SQLException {

        var sql = """
                INSERT INTO invoice_line
                    (invoice_id, consultation_procedure_id, label,
                     quantity, unit_price, line_amount)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        try (var statement = connection.prepareStatement(sql)) {
            for (var line : lines) {
                statement.setLong(1, invoiceId);
                statement.setLong(2, line.getConsultationProcedureId());
                statement.setString(3, line.getLabel());
                statement.setInt(4, line.getQuantity());
                statement.setBigDecimal(5, line.getUnitPrice());
                statement.setBigDecimal(6, line.getLineAmount());
                statement.addBatch();
            }

            statement.executeBatch();
        }
    }

    @Override
    public InvoicePdfData findInvoicePdfData(Long invoiceId) {
        var invoice = findById(invoiceId).orElse(null);
        if (invoice == null) return null;

        var sql = """
                SELECT p.nom, p.prenom, p.adresse
                FROM consultation c
                JOIN dossiers_medicaux d ON d.id_dossier = c.medical_record_id
                JOIN patients p ON p.id_patient = d.id_patient
                WHERE c.id = ?
                """;

        try (var statement = JdbcUtil.prepareStatement(connection, sql, false, invoice.getConsultationId());
             var rs = statement.executeQuery()) {

            if (!rs.next()) return null;

            var firstName = rs.getString("prenom") == null ? "" : " " + rs.getString("prenom");

            return new InvoicePdfData(
                    invoice.getNumber(),
                    invoice.getInvoiceDate().toLocalDate(),
                    invoice.isDraft(),
                    rs.getString("nom") + firstName,
                    rs.getString("adresse"),
                    invoice.getLines(),
                    invoice.getTotalAmount(),
                    "MAD");

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Error while reading the invoice to print", e);
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static Optional<Invoice> first(List<Invoice> invoices) {
        return invoices.isEmpty()
                ? Optional.empty()
                : Optional.of(invoices.getFirst());
    }

    private List<Invoice> find(String sql, Object... parameters) {
        var invoices = new ArrayList<Invoice>();

        try (var statement = JdbcUtil.prepareStatement(
                connection, sql, false, parameters);
             var resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                invoices.add(mapInvoice(resultSet));
            }

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Error while reading invoices", e);
        }

        attachLines(invoices);
        return invoices;
    }

    /** One query per batch of invoices instead of one per invoice. */
    private void attachLines(List<Invoice> invoices) {
        if (invoices.isEmpty()) return;

        var byId = new HashMap<Long, Invoice>();
        for (var invoice : invoices) {
            byId.put(invoice.getId(), invoice);
        }

        var ids = new ArrayList<>(byId.keySet());

        for (var from = 0; from < ids.size(); from += LINE_BATCH_SIZE) {
            var chunk = ids.subList(
                    from, Math.min(from + LINE_BATCH_SIZE, ids.size()));

            var sql = SELECT_LINES
                    + "WHERE invoice_id IN (" + placeholders(chunk.size()) + ")"
                    + " ORDER BY invoice_id, id";

            try (var statement = JdbcUtil.prepareStatement(
                    connection, sql, false, chunk.toArray());
                 var resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    var line = mapLine(resultSet);
                    byId.get(line.getInvoiceId()).addLine(line);
                }

            } catch (SQLException e) {
                throw JdbcUtil.dataAccessException(
                        "Error while reading invoice lines", e);
            }
        }
    }

    private static String placeholders(int count) {
        return String.join(",", Collections.nCopies(count, "?"));
    }

    private static Invoice mapInvoice(ResultSet rs) throws SQLException {
        var invoice = new Invoice();

        invoice.setId(rs.getLong("id"));
        invoice.setNumber(rs.getString("number"));
        invoice.setConsultationId(rs.getLong("consultation_id"));
        invoice.setInvoiceDate(toLocalDateTime(rs.getTimestamp("invoice_date")));
        invoice.setTotalAmount(rs.getBigDecimal("total_amount"));
        invoice.setStatus(InvoiceStatus.valueOf(rs.getString("status")));
        invoice.setAuthorId(rs.getLong("author_id"));
        invoice.setValidatedAt(toLocalDateTime(rs.getTimestamp("validated_at")));

        return invoice;
    }

    private static InvoiceLine mapLine(ResultSet rs) throws SQLException {
        var line = new InvoiceLine();

        line.setId(rs.getLong("id"));
        line.setInvoiceId(rs.getLong("invoice_id"));
        line.setConsultationProcedureId(rs.getLong("consultation_procedure_id"));
        line.setLabel(rs.getString("label"));
        line.setQuantity(rs.getInt("quantity"));
        line.setUnitPrice(rs.getBigDecimal("unit_price"));
        line.setLineAmount(rs.getBigDecimal("line_amount"));

        return line;
    }

    private static LocalDateTime toLocalDateTime(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }
}
