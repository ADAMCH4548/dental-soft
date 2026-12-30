package ma.dentalPro.repository.api.invoice;

import ma.dentalPro.domain.invoice.BillableConsultation;

import java.util.Optional;

/**
 * Read-only view of consultations, limited to what invoicing needs.
 * The consultation module belongs to another team; when it provides its own
 * repository, only the implementation of this interface has to change.
 */
public interface BillableConsultationRepo {

    /**
     * Locks the consultation row until the transaction ends, so two clients
     * cannot invoice the same consultation at once.
     */
    Optional<BillableConsultation> findByIdForUpdate(Long consultationId);
}
