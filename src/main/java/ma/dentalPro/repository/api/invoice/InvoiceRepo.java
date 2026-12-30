package ma.dentalPro.repository.api.invoice;

import ma.dentalPro.domain.invoice.Invoice;
import ma.dentalPro.domain.invoice.InvoicePdfData;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Persistence of invoices and their lines (one aggregate).
 *
 * Read methods return invoices with their lines loaded. Methods never
 * start or commit a transaction: the service wraps them in a
 * JdbcTransactionManager when several calls must succeed together.
 * Technical failures throw RepositoryException.
 */
public interface InvoiceRepo {

    Optional<Invoice> findById(Long id);

    /** Same as findById, but locks the invoice row until the transaction ends. */
    Optional<Invoice> findByIdForUpdate(Long id);

    Optional<Invoice> findByNumber(String number);

    Optional<Invoice> findByConsultationId(Long consultationId);

    /** Newest first. */
    List<Invoice> findAll();

    /** Both dates inclusive. Newest first. */
    List<Invoice> findByDateRange(LocalDate start, LocalDate end);

    /** Newest first. */
    List<Invoice> findByPatientId(Long patientId);

    /**
     * Inserts the invoice and its lines, assigns the invoice number from the
     * generated id, and returns the saved invoice with all ids filled in.
     */
    Invoice save(Invoice invoice);

    /**
     * Sets status VALIDATED and validated_at, only if the invoice is still a
     * DRAFT. Returns false when no row was changed.
     */
    boolean markValidated(Long invoiceId, LocalDateTime validatedAt);

    InvoicePdfData findInvoicePdfData(Long invoiceId);
}
