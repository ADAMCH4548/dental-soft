package ma.dentalPro.repository.mySql.clinical;

import ma.dentalPro.domain.consultation.Consultation;
import ma.dentalPro.domain.consultation.ConsultationAct;
import ma.dentalPro.domain.enums.ConsultationStatus;
import ma.dentalPro.repository.api.clinical.ConsultationRepo;
import ma.dentalPro.repository.jdbc.Jdbc;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class ConsultationRepoImpl implements ConsultationRepo {
    private static final String SELECT = """
            SELECT c.id, c.doctor_id, c.appointment_id, c.consultation_date, c.reason, c.observations,
                   c.diagnosis, c.status, p.id_patient,
                   CONCAT(p.nom, ' ', COALESCE(p.prenom, '')) AS patient_name,
                   CONCAT('Dr ', u.prenom, ' ', u.nom) AS doctor_name, i.id AS invoice_id
            FROM consultation c
            JOIN dossiers_medicaux d ON d.id_dossier = c.medical_record_id
            JOIN patients p ON p.id_patient = d.id_patient
            JOIN utilisateurs u ON u.id_utilisateur = c.doctor_id
            LEFT JOIN invoice i ON i.consultation_id = c.id
            """;

    private final Connection connection;

    public ConsultationRepoImpl(Connection connection) { this.connection = connection; }

    @Override public List<Consultation> findAll() {
        return Jdbc.query(connection, this::map, SELECT + "ORDER BY c.consultation_date DESC, c.id DESC");
    }

    @Override public List<Consultation> findByPatient(long patientId) {
        return Jdbc.query(connection, this::map, SELECT
                + "WHERE p.id_patient = ? ORDER BY c.consultation_date DESC, c.id DESC", patientId);
    }

    @Override public Optional<Consultation> findById(Long id) {
        return Jdbc.query(connection, this::map, SELECT + "WHERE c.id = ?", id).stream().findFirst();
    }

    @Override public Optional<Consultation> findByIdForUpdate(Long id) {
        Jdbc.query(connection, rs -> rs.getLong(1), "SELECT id FROM consultation WHERE id = ? FOR UPDATE", id);
        return findById(id);
    }

    @Override public Long insert(Long recordId, Long appointmentId, Long doctorId, LocalDateTime date, String reason) {
        return Jdbc.insert(connection, """
                INSERT INTO consultation (medical_record_id, appointment_id, doctor_id, consultation_date, reason)
                VALUES (?, ?, ?, ?, ?)""", recordId, appointmentId, doctorId, Timestamp.valueOf(date), reason);
    }

    @Override public void updateNotes(Long id, String reason, String observations, String diagnosis) {
        Jdbc.update(connection, "UPDATE consultation SET reason = ?, observations = ?, diagnosis = ? WHERE id = ?",
                reason, observations, diagnosis, id);
    }

    @Override public void markValidated(Long id) {
        Jdbc.update(connection, "UPDATE consultation SET status = 'VALIDATED' WHERE id = ?", id);
    }

    @Override public void addAct(Long consultationId, ConsultationAct a) {
        Jdbc.insert(connection, """
                INSERT INTO consultation_procedure
                    (consultation_id, procedure_id, procedure_label, quantity, applied_price, tooth_or_area, remark)
                VALUES (?, ?, ?, ?, ?, ?, ?)""",
                consultationId, a.procedureId(), a.label(), a.quantity(), a.price(), a.tooth(), a.remark());
    }

    @Override public boolean removeAct(Long consultationId, Long actId) {
        return Jdbc.update(connection, "DELETE FROM consultation_procedure WHERE id = ? AND consultation_id = ?",
                actId, consultationId) == 1;
    }

    private Consultation map(ResultSet rs) throws SQLException {
        var id = rs.getLong("id");
        var acts = Jdbc.query(connection, a -> new ConsultationAct(a.getLong("id"), a.getLong("procedure_id"),
                a.getString("procedure_label"), a.getInt("quantity"), a.getBigDecimal("applied_price"),
                a.getString("tooth_or_area"), a.getString("remark")),
                "SELECT * FROM consultation_procedure WHERE consultation_id = ? ORDER BY id", id);
        return new Consultation(id, rs.getLong("id_patient"), rs.getString("patient_name").trim(),
                rs.getLong("doctor_id"), rs.getString("doctor_name"), Jdbc.nullableLong(rs, "appointment_id"),
                rs.getTimestamp("consultation_date").toLocalDateTime(), rs.getString("reason"),
                rs.getString("observations"), rs.getString("diagnosis"),
                ConsultationStatus.valueOf(rs.getString("status")), Jdbc.nullableLong(rs, "invoice_id"), acts);
    }
}
