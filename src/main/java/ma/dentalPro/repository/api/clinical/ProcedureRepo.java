package ma.dentalPro.repository.api.clinical;

import ma.dentalPro.domain.consultation.ProcedureItem;
import java.util.List;
import java.util.Optional;

public interface ProcedureRepo {
    List<ProcedureItem> findAll();
    Optional<ProcedureItem> findById(Long id);
    boolean labelExists(String label, Long excludedId);
    void save(ProcedureItem item);
}
