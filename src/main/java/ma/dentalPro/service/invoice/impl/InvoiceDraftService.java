package ma.dentalPro.service.invoice.impl;

import ma.dentalPro.domain.enums.InvoiceStatus;
import ma.dentalPro.domain.invoice.Invoice;
import ma.dentalPro.domain.invoice.InvoiceCalculator;
import ma.dentalPro.dto.invoice.mapper.InvoiceDtoMapper;
import ma.dentalPro.dto.invoice.response.InvoiceDto;
import ma.dentalPro.repository.api.invoice.BillableConsultationRepo;
import ma.dentalPro.repository.api.invoice.InvoiceRepo;
import ma.dentalPro.service.invoice.exception.InvoiceRuleException;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;

/** Création transactionnelle du brouillon à partir des soins validés. */
public final class InvoiceDraftService {
    private final InvoiceRepo invoiceRepo;
    private final BillableConsultationRepo consultationRepo;
    private final JdbcTransactionManager transactionManager;

    public InvoiceDraftService(InvoiceRepo invoices, BillableConsultationRepo consultations,
                               JdbcTransactionManager transactions) {
        invoiceRepo = invoices;
        consultationRepo = consultations;
        transactionManager = transactions;
    }

    private static void requirePositive(Long id, String message) {
        if (id == null || id <= 0) throw new InvoiceRuleException(message);
    }

    public InvoiceDto createFromConsultation(Long consultationId, Long authorId) {
        requirePositive(consultationId, "Invalid consultation ID.");
        requirePositive(authorId, "Invalid author ID.");

        return transactionManager.execute(() -> {

            // Lock the consultation so it cannot be invoiced twice at once.
            var consultation = consultationRepo
                    .findByIdForUpdate(consultationId)
                    .orElseThrow(() -> new InvoiceRuleException(
                            "Consultation introuvable : " + consultationId));

            if (!consultation.validated()) {
                throw new InvoiceRuleException(
                        "La consultation doit être validée avant d'être facturée.");
            }

            if (invoiceRepo.findByConsultationId(consultationId).isPresent()) {
                throw new InvoiceRuleException(
                        "Une facture existe déjà pour cette consultation.");
            }

            var lines = consultation.procedures();

            if (lines.isEmpty()) {
                throw new InvoiceRuleException(
                        "Impossible de facturer une consultation sans acte.");
            }

            var total = InvoiceCalculator.total(lines);

            if (total.signum() <= 0) {
                throw new InvoiceRuleException(
                        "Le total de la facture doit être supérieur à zéro.");
            }

            var invoice = new Invoice();
            invoice.setConsultationId(consultationId);
            invoice.setInvoiceDate(java.time.LocalDateTime.now());
            invoice.setTotalAmount(total);
            invoice.setStatus(InvoiceStatus.DRAFT);
            invoice.setAuthorId(authorId);
            invoice.setLines(lines);

            return InvoiceDtoMapper.toDto(invoiceRepo.save(invoice));
        });
    }
}
