package ma.dentalPro.repository.mySql.clinical;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import ma.dentalPro.dto.appointment.response.WaitingEntry;
import ma.dentalPro.repository.jdbc.Jdbc;

public class WaitingRoomRepo {
    private final Connection db;

    public WaitingRoomRepo(Connection db) { this.db = db; }

    private static final String SELECT = """
            SELECT w.*, p.id_patient, CONCAT(p.nom, ' ', COALESCE(p.prenom, '')) AS patient_name,
                   CONCAT('Dr ', u.prenom, ' ', u.nom) AS doctor_name
              FROM waiting_entry w
              JOIN dossiers_medicaux d ON d.id_dossier = w.medical_record_id
              JOIN patients p ON p.id_patient = d.id_patient
              JOIN utilisateurs u ON u.id_utilisateur = w.doctor_id
            """;

    private static WaitingEntry map(ResultSet rs) throws SQLException {
        var call = rs.getTimestamp("called_at");
        return new WaitingEntry(rs.getLong("id"), rs.getLong("id_patient"), rs.getString("patient_name").trim(),
                rs.getLong("doctor_id"), rs.getString("doctor_name"), Jdbc.nullableLong(rs, "appointment_id"),
                rs.getString("reason"), rs.getTimestamp("arrived_at").toLocalDateTime(),
                call == null ? null : call.toLocalDateTime(), rs.getBoolean("active"), rs.getBoolean("acknowledged"));
    }

    public List<WaitingEntry> queue(Long doctor) {
        return Jdbc.query(db, WaitingRoomRepo::map, SELECT + """
                WHERE w.active = TRUE AND (? IS NULL OR w.doctor_id = ?)
                ORDER BY w.arrived_at, w.id""", doctor, doctor);
    }

    public List<WaitingEntry> calls() {
        return Jdbc.query(db, WaitingRoomRepo::map, SELECT + """
                WHERE w.called_at IS NOT NULL AND w.acknowledged = FALSE
                ORDER BY w.called_at, w.id""");
    }

    public Optional<WaitingEntry> lock(long id) {
        return Jdbc.query(db, WaitingRoomRepo::map, SELECT + "WHERE w.id = ? AND w.active = TRUE FOR UPDATE", id)
                .stream().findFirst();
    }

    public Optional<Long> lockRecord(long patient) {
        return Jdbc.query(db, rs -> rs.getLong(1),
                "SELECT id_dossier FROM dossiers_medicaux WHERE id_patient = ? FOR UPDATE", patient)
                .stream().findFirst();
    }

    public Optional<Long> activeId(long record) {
        return Jdbc.query(db, rs -> rs.getLong(1),
                "SELECT id FROM waiting_entry WHERE medical_record_id = ? AND active = TRUE FOR UPDATE", record)
                .stream().findFirst();
    }

    public void add(long record, long doctor, Long appointment, String reason) {
        Jdbc.update(db, """
                INSERT INTO waiting_entry (medical_record_id, doctor_id, appointment_id, reason)
                VALUES (?, ?, ?, ?)""", record, doctor, appointment, reason);
    }

    public void call(long id) {
        Jdbc.update(db, "UPDATE waiting_entry SET called_at = CURRENT_TIMESTAMP WHERE id = ?", id);
    }

    public void acknowledge(long id) {
        Jdbc.update(db, "UPDATE waiting_entry SET acknowledged = TRUE WHERE id = ? AND called_at IS NOT NULL", id);
        Jdbc.update(db, "DELETE FROM waiting_entry WHERE id = ? AND active IS NULL", id);
    }

    public void leave(long id, boolean keepCall) {
        if (keepCall) Jdbc.update(db, "UPDATE waiting_entry SET active = NULL WHERE id = ?", id);
        else Jdbc.update(db, "DELETE FROM waiting_entry WHERE id = ?", id);
    }
}
