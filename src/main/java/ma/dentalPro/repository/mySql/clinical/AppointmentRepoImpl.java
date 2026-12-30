package ma.dentalPro.repository.mySql.clinical;

import ma.dentalPro.domain.appointment.Appointment;
import ma.dentalPro.domain.appointment.AppointmentSlot;
import ma.dentalPro.domain.enums.AppointmentStatus;
import ma.dentalPro.repository.api.clinical.AppointmentRepo;
import ma.dentalPro.repository.jdbc.Jdbc;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class AppointmentRepoImpl implements AppointmentRepo {
    private static final String SELECT = """
            SELECT a.id, a.doctor_id, a.start_time, a.end_time, a.reason, a.status, a.admin_notes,
                   p.id_patient, CONCAT(p.nom, ' ', COALESCE(p.prenom, '')) AS patient_name,
                   CONCAT('Dr ', u.prenom, ' ', u.nom) AS doctor_name, c.id AS consultation_id
            FROM appointment a
            JOIN dossiers_medicaux d ON d.id_dossier = a.medical_record_id
            JOIN patients p ON p.id_patient = d.id_patient
            JOIN utilisateurs u ON u.id_utilisateur = a.doctor_id
            LEFT JOIN consultation c ON c.appointment_id = a.id
            """;

    private final Connection connection;

    public AppointmentRepoImpl(Connection connection) { this.connection = connection; }

    @Override public List<Appointment> findBetween(LocalDateTime from, LocalDateTime to, Long doctorId) {
        var sql = SELECT + "WHERE a.start_time >= ? AND a.start_time < ? "
                + "AND (? IS NULL OR a.doctor_id = ?) ORDER BY a.start_time";
        return Jdbc.query(connection, AppointmentRepoImpl::map, sql,
                Timestamp.valueOf(from), Timestamp.valueOf(to), doctorId, doctorId);
    }

    @Override public List<Appointment> findByPatient(Long patientId) {
        return Jdbc.query(connection, AppointmentRepoImpl::map,
                SELECT + "WHERE p.id_patient = ? ORDER BY a.start_time DESC", patientId);
    }

    @Override public Optional<Appointment> findById(Long id) {
        return Jdbc.query(connection, AppointmentRepoImpl::map, SELECT + "WHERE a.id = ?", id)
                .stream().findFirst();
    }

    @Override public void lockAppointment(Long id) {
        Jdbc.query(connection, rs -> rs.getLong(1), "SELECT id FROM appointment WHERE id = ? FOR UPDATE", id);
    }

    @Override public boolean isWaiting(Long id) {
        return !Jdbc.query(connection, rs -> rs.getLong(1),
                "SELECT id FROM waiting_entry WHERE appointment_id = ? AND active = TRUE", id).isEmpty();
    }

    @Override public Long insert(Long recordId, AppointmentSlot r) {
        return Jdbc.insert(connection, """
                INSERT INTO appointment (medical_record_id, doctor_id, start_time, end_time, reason, admin_notes)
                VALUES (?, ?, ?, ?, ?, ?)""",
                recordId, r.doctorId(), Timestamp.valueOf(r.start()), Timestamp.valueOf(r.end()), r.reason(), r.notes());
    }

    @Override public void update(Long id, Long recordId, AppointmentSlot r) {
        Jdbc.update(connection, """
                UPDATE appointment SET medical_record_id = ?, doctor_id = ?, start_time = ?, end_time = ?,
                       reason = ?, admin_notes = ? WHERE id = ?""",
                recordId, r.doctorId(), Timestamp.valueOf(r.start()), Timestamp.valueOf(r.end()),
                r.reason(), r.notes(), id);
    }

    @Override public void cancel(Long id) {
        Jdbc.update(connection, "UPDATE appointment SET status = 'CANCELLED' WHERE id = ?", id);
    }

    @Override public void lockDoctor(Long doctorId) {
        Jdbc.query(connection, rs -> rs.getLong(1),
                "SELECT id_utilisateur FROM medecins WHERE id_utilisateur = ? FOR UPDATE", doctorId);
    }

    @Override public boolean overlaps(Long doctorId, Long recordId, LocalDateTime start,
                                      LocalDateTime end, Long excludedId) {
        return !Jdbc.query(connection, rs -> rs.getLong(1), """
                SELECT id FROM appointment
                WHERE status = 'PLANNED' AND (doctor_id = ? OR medical_record_id = ?)
                  AND start_time < ? AND end_time > ? AND id <> ?""",
                doctorId, recordId, Timestamp.valueOf(end), Timestamp.valueOf(start),
                excludedId == null ? 0L : excludedId).isEmpty();
    }

    private static Appointment map(ResultSet rs) throws SQLException {
        return new Appointment(rs.getLong("id"), rs.getLong("id_patient"), rs.getString("patient_name").trim(),
                rs.getLong("doctor_id"), rs.getString("doctor_name"),
                rs.getTimestamp("start_time").toLocalDateTime(), rs.getTimestamp("end_time").toLocalDateTime(),
                rs.getString("reason"), AppointmentStatus.valueOf(rs.getString("status")),
                rs.getString("admin_notes"), Jdbc.nullableLong(rs, "consultation_id"));
    }
}
