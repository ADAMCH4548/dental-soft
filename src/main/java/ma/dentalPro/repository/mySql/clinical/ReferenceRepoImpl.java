package ma.dentalPro.repository.mySql.clinical;

import ma.dentalPro.dto.reference.Choice;
import ma.dentalPro.repository.api.clinical.ReferenceRepo;
import ma.dentalPro.repository.jdbc.Jdbc;
import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public class ReferenceRepoImpl implements ReferenceRepo {
    private final Connection connection;

    public ReferenceRepoImpl(Connection connection) { this.connection = connection; }

    @Override public List<Choice> doctors() {
        return Jdbc.query(connection, rs -> new Choice(rs.getLong(1), "Dr " + rs.getString(2) + " " + rs.getString(3)), """
                SELECT u.id_utilisateur, u.prenom, u.nom FROM medecins m
                JOIN utilisateurs u ON u.id_utilisateur = m.id_utilisateur
                JOIN staff s ON s.id_utilisateur = m.id_utilisateur AND s.actif = TRUE ORDER BY u.nom""");
    }

    @Override public List<Choice> patients() {
        return Jdbc.query(connection, rs -> {
            var cin = rs.getString("cin");
            var name = rs.getString("nom") + " " + (rs.getString("prenom") == null ? "" : rs.getString("prenom"));
            return new Choice(rs.getLong("id_patient"), name.trim() + (cin == null ? "" : " (" + cin + ")"));
        }, "SELECT id_patient, nom, prenom, cin FROM patients ORDER BY nom, prenom");
    }

    @Override public List<String> antecedents(Long patientId) {
        return Jdbc.query(connection, rs -> rs.getString(1) + " (" + rs.getString(2).toLowerCase() + ")", """
                SELECT a.libelle, a.priorite FROM patient_antecedents pa
                JOIN antecedents a ON a.id_antecedent = pa.id_antecedent
                WHERE pa.id_patient = ? ORDER BY a.priorite, a.libelle""", patientId);
    }

    @Override public Optional<Long> medicalRecordId(Long patientId) {
        return Jdbc.query(connection, rs -> rs.getLong(1),
                "SELECT id_dossier FROM dossiers_medicaux WHERE id_patient = ?", patientId).stream().findFirst();
    }
}
