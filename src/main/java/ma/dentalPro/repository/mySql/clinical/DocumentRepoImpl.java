package ma.dentalPro.repository.mySql.clinical;

import ma.dentalPro.domain.consultation.MedicalDocument;
import ma.dentalPro.domain.enums.DocumentType;
import ma.dentalPro.repository.api.clinical.DocumentRepo;
import ma.dentalPro.repository.jdbc.Jdbc;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class DocumentRepoImpl implements DocumentRepo {
    private static final String SELECT = """
            SELECT m.id, m.consultation_id, m.type, m.content, m.rest_days, m.created_at, c.consultation_date,
                   CONCAT(p.nom, ' ', COALESCE(p.prenom, '')) AS patient_name, p.date_naissance,
                   CONCAT('Dr ', u.prenom, ' ', u.nom) AS doctor_name
            FROM medical_document m
            JOIN consultation c ON c.id = m.consultation_id
            JOIN dossiers_medicaux d ON d.id_dossier = c.medical_record_id
            JOIN patients p ON p.id_patient = d.id_patient
            JOIN utilisateurs u ON u.id_utilisateur = c.doctor_id
            """;

    private final Connection connection;

    public DocumentRepoImpl(Connection connection) { this.connection = connection; }

    @Override public List<MedicalDocument> findByConsultation(Long consultationId) {
        return Jdbc.query(connection, DocumentRepoImpl::map,
                SELECT + "WHERE m.consultation_id = ? ORDER BY m.id", consultationId);
    }

    @Override public Optional<MedicalDocument> findById(Long id) {
        return Jdbc.query(connection, DocumentRepoImpl::map, SELECT + "WHERE m.id = ?", id).stream().findFirst();
    }

    @Override public void insert(Long consultationId, DocumentType type, String content, int restDays) {
        Jdbc.insert(connection,
                "INSERT INTO medical_document (consultation_id, type, content, rest_days) VALUES (?, ?, ?, ?)",
                consultationId, type.name(), content, restDays);
    }

    private static MedicalDocument map(ResultSet rs) throws SQLException {
        var birth = rs.getDate("date_naissance");
        return new MedicalDocument(rs.getLong("id"), rs.getLong("consultation_id"),
                DocumentType.valueOf(rs.getString("type")), rs.getString("content"), rs.getInt("rest_days"),
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getTimestamp("consultation_date").toLocalDateTime(), rs.getString("patient_name").trim(),
                birth == null ? null : birth.toLocalDate(), rs.getString("doctor_name"));
    }
}
