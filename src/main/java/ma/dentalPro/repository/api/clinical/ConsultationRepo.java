package ma.dentalPro.repository.api.clinical;

import ma.dentalPro.domain.consultation.Consultation;
import ma.dentalPro.domain.consultation.ConsultationAct;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ConsultationRepo {
    /** Newest first, acts included. */
    List<Consultation> findAll();
    List<Consultation> findByPatient(long patientId);
    Optional<Consultation> findById(Long id);
    Optional<Consultation> findByIdForUpdate(Long id);
    Long insert(Long medicalRecordId, Long appointmentId, Long doctorId, LocalDateTime date, String reason);
    void updateNotes(Long id, String reason, String observations, String diagnosis);
    void markValidated(Long id);
    void addAct(Long consultationId, ConsultationAct act);
    boolean removeAct(Long consultationId, Long actId);
}
