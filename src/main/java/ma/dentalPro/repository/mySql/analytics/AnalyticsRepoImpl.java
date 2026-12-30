package ma.dentalPro.repository.mySql.analytics;

import java.sql.Connection;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import ma.dentalPro.domain.analytics.ActivityCounts;
import ma.dentalPro.domain.analytics.DailyRevenue;
import ma.dentalPro.domain.analytics.DoctorRevenue;
import ma.dentalPro.domain.analytics.ProcedureRevenue;
import ma.dentalPro.repository.api.analytics.AnalyticsRepo;
import ma.dentalPro.repository.jdbc.Jdbc;

public class AnalyticsRepoImpl implements AnalyticsRepo {
    private final Connection connection;

    public AnalyticsRepoImpl(Connection connection) { this.connection = connection; }

    @Override
    public List<DailyRevenue> revenueByDay(LocalDateTime from, LocalDateTime to, Long doctorId) {
        var sql = """
                SELECT CAST(i.validated_at AS DATE) AS invoice_day, COUNT(*) AS invoice_count,
                       SUM(i.total_amount) AS amount
                FROM invoice i
                JOIN consultation c ON c.id = i.consultation_id
                """ + validatedInvoices(doctorId) + """
                GROUP BY CAST(i.validated_at AS DATE)
                ORDER BY CAST(i.validated_at AS DATE)
                """;
        return Jdbc.query(connection,
                rs -> new DailyRevenue(rs.getDate("invoice_day").toLocalDate(), rs.getInt("invoice_count"),
                        rs.getBigDecimal("amount")),
                sql, period(from, to, doctorId));
    }

    @Override
    public List<DoctorRevenue> revenueByDoctor(LocalDateTime from, LocalDateTime to, Long doctorId) {
        var sql = """
                SELECT c.doctor_id, CONCAT('Dr ', u.prenom, ' ', u.nom) AS doctor_name,
                       COUNT(*) AS invoice_count, SUM(i.total_amount) AS amount
                FROM invoice i
                JOIN consultation c ON c.id = i.consultation_id
                JOIN utilisateurs u ON u.id_utilisateur = c.doctor_id
                """ + validatedInvoices(doctorId) + """
                GROUP BY c.doctor_id, u.prenom, u.nom
                ORDER BY SUM(i.total_amount) DESC, u.nom
                """;
        return Jdbc.query(connection,
                rs -> new DoctorRevenue(rs.getLong("doctor_id"), rs.getString("doctor_name"),
                        rs.getInt("invoice_count"), rs.getBigDecimal("amount")),
                sql, period(from, to, doctorId));
    }

    @Override
    public List<ProcedureRevenue> revenueByProcedure(LocalDateTime from, LocalDateTime to, Long doctorId, int limit) {
        var sql = """
                SELECT l.label, SUM(l.quantity) AS total_quantity, SUM(l.line_amount) AS amount
                FROM invoice_line l
                JOIN invoice i ON i.id = l.invoice_id
                JOIN consultation c ON c.id = i.consultation_id
                """ + validatedInvoices(doctorId) + """
                GROUP BY l.label
                ORDER BY SUM(l.line_amount) DESC, l.label
                LIMIT ?
                """;
        var parameters = new ArrayList<>(List.of(period(from, to, doctorId)));
        parameters.add(limit);
        return Jdbc.query(connection,
                rs -> new ProcedureRevenue(rs.getString("label"), rs.getInt("total_quantity"),
                        rs.getBigDecimal("amount")),
                sql, parameters.toArray());
    }

    @Override
    public ActivityCounts activity(LocalDateTime from, LocalDateTime to, Long doctorId) {
        var planned = count("SELECT COUNT(*) FROM appointment a WHERE a.status = 'PLANNED' "
                + "AND a.start_time >= ? AND a.start_time < ?" + doctorFilter("a.doctor_id", doctorId),
                period(from, to, doctorId));
        var cancelled = count("SELECT COUNT(*) FROM appointment a WHERE a.status = 'CANCELLED' "
                + "AND a.start_time >= ? AND a.start_time < ?" + doctorFilter("a.doctor_id", doctorId),
                period(from, to, doctorId));
        var consultations = count("SELECT COUNT(*) FROM consultation c WHERE c.status = 'VALIDATED' "
                + "AND c.consultation_date >= ? AND c.consultation_date < ?" + doctorFilter("c.doctor_id", doctorId),
                period(from, to, doctorId));
        // A new patient is a new medical record; records are not tied to the doctor who treats the patient.
        Integer newPatients = doctorId != null ? null
                : count("SELECT COUNT(*) FROM dossiers_medicaux d "
                        + "WHERE d.date_creation >= ? AND d.date_creation < ?", period(from, to, null));
        return new ActivityCounts(planned, cancelled, consultations, newPatients);
    }

    /** WHERE clause shared by the revenue queries: validated in the period, optionally for one doctor. */
    private static String validatedInvoices(Long doctorId) {
        return "WHERE i.status = 'VALIDATED' AND i.validated_at >= ? AND i.validated_at < ?"
                + doctorFilter("c.doctor_id", doctorId) + "\n";
    }

    private static String doctorFilter(String column, Long doctorId) {
        return doctorId == null ? "" : " AND " + column + " = ?";
    }

    /** from, to and, when filtering by doctor, the doctor id, in the order of the placeholders. */
    private static Object[] period(LocalDateTime from, LocalDateTime to, Long doctorId) {
        return doctorId == null
                ? new Object[]{Timestamp.valueOf(from), Timestamp.valueOf(to)}
                : new Object[]{Timestamp.valueOf(from), Timestamp.valueOf(to), doctorId};
    }

    private int count(String sql, Object... parameters) {
        return Jdbc.query(connection, rs -> rs.getInt(1), sql, parameters).getFirst();
    }
}
