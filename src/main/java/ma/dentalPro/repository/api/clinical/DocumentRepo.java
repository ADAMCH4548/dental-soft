package ma.dentalPro.repository.api.clinical;

import ma.dentalPro.domain.consultation.MedicalDocument;
import ma.dentalPro.domain.enums.DocumentType;
import java.util.List;
import java.util.Optional;

public interface DocumentRepo {
    List<MedicalDocument> findByConsultation(Long consultationId);
    Optional<MedicalDocument> findById(Long id);
    void insert(Long consultationId, DocumentType type, String content, int restDays);
}
