package ma.dentalPro.repository.api.clinical;

import ma.dentalPro.dto.reference.Choice;
import java.util.List;
import java.util.Optional;

public interface ReferenceRepo {
    List<Choice> doctors();
    List<Choice> patients();
    List<String> antecedents(Long patientId);
    Optional<Long> medicalRecordId(Long patientId);
}
