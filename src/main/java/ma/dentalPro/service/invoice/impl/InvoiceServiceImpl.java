package ma.dentalPro.service.invoice.impl;

import ma.dentalPro.domain.enums.InvoiceStatus;
import ma.dentalPro.domain.invoice.Invoice;
import ma.dentalPro.domain.invoice.InvoiceCalculator;
import ma.dentalPro.domain.invoice.InvoicePdfData;
import ma.dentalPro.dto.invoice.mapper.InvoiceDtoMapper;
import ma.dentalPro.dto.invoice.response.InvoiceDto;
import ma.dentalPro.repository.api.invoice.BillableConsultationRepo;
import ma.dentalPro.repository.api.invoice.InvoiceRepo;
import ma.dentalPro.service.invoice.api.InvoicePdfService;
import ma.dentalPro.service.invoice.api.InvoiceService;
import ma.dentalPro.service.invoice.exception.InvoiceException;
import ma.dentalPro.service.invoice.exception.InvoiceNotFoundException;
import ma.dentalPro.service.invoice.exception.InvoiceRuleException;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

public class InvoiceServiceImpl implements InvoiceService {

    private final InvoiceRepo invoiceRepo;
    private final BillableConsultationRepo consultationRepo;
    private final InvoicePdfService pdfService;

    private final JdbcTransactionManager transactionManager;
    private final Clock clock;

    /** Used by ApplicationContext (reflection): system clock. */
    public InvoiceServiceImpl(
            InvoiceRepo invoiceRepo,
            BillableConsultationRepo consultationRepo,
            JdbcTransactionManager transactionManager,
            InvoicePdfService pdfService
    ) {
        this(invoiceRepo, consultationRepo, transactionManager, pdfService,
                Clock.systemDefaultZone());
    }

    public InvoiceServiceImpl(
            InvoiceRepo invoiceRepo,
            BillableConsultationRepo consultationRepo,
            JdbcTransactionManager transactionManager,
            InvoicePdfService pdfService,
            Clock clock
    ) {
        if (invoiceRepo == null || consultationRepo == null
                || transactionManager == null
                || pdfService == null || clock == null) {
            throw new IllegalArgumentException(
                    "InvoiceServiceImpl dependencies cannot be null.");
        }

        this.invoiceRepo = invoiceRepo;
        this.consultationRepo = consultationRepo;
        this.transactionManager = transactionManager;
        this.pdfService = pdfService;
        this.clock = clock;
    }

    // ------------------------------------------------------------------
    // Create
    // ------------------------------------------------------------------

    @Override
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
            invoice.setInvoiceDate(now());
            invoice.setTotalAmount(total);
            invoice.setStatus(InvoiceStatus.DRAFT);
            invoice.setAuthorId(authorId);
            invoice.setLines(lines);

            return InvoiceDtoMapper.toDto(invoiceRepo.save(invoice));
        });
    }

    // ------------------------------------------------------------------
    // Read
    // ------------------------------------------------------------------

    @Override
    public InvoiceDto findById(Long id) {
        requirePositive(id, "Invalid invoice ID.");

        return InvoiceDtoMapper.toDto(invoiceRepo.findById(id)
                .orElseThrow(() -> new InvoiceNotFoundException(
                        "Facture introuvable : " + id)));
    }

    @Override
    public InvoiceDto findByNumber(String number) {
        if (number == null || number.isBlank()) {
            throw new IllegalArgumentException("Invalid invoice number.");
        }

        var trimmed = number.trim();

        return InvoiceDtoMapper.toDto(invoiceRepo.findByNumber(trimmed)
                .orElseThrow(() -> new InvoiceNotFoundException(
                        "Facture introuvable : " + trimmed)));
    }

    @Override
    public InvoiceDto findByConsultationId(Long consultationId) {
        requirePositive(consultationId, "Invalid consultation ID.");

        return InvoiceDtoMapper.toDto(
                invoiceRepo.findByConsultationId(consultationId)
                        .orElseThrow(() -> new InvoiceNotFoundException(
                                "No invoice for consultation: " + consultationId)));
    }

    @Override
    public List<InvoiceDto> findAll() {
        return InvoiceDtoMapper.toDtos(invoiceRepo.findAll());
    }

    @Override
    public List<InvoiceDto> findByPatientId(Long patientId) {
        requirePositive(patientId, "Invalid patient ID.");

        return InvoiceDtoMapper.toDtos(invoiceRepo.findByPatientId(patientId));
    }

    @Override
    public List<InvoiceDto> findByDateRange(LocalDate start, LocalDate end) {
        if (start == null || end == null || end.isBefore(start)) {
            throw new IllegalArgumentException("Invalid date range.");
        }

        return InvoiceDtoMapper.toDtos(invoiceRepo.findByDateRange(start, end));
    }

    // ------------------------------------------------------------------
    // Validate
    // ------------------------------------------------------------------

    @Override
    public InvoiceDto validate(Long invoiceId) {
        requirePositive(invoiceId, "Invalid invoice ID.");

        return transactionManager.execute(() -> {

            var invoice = invoiceRepo.findByIdForUpdate(invoiceId)
                    .orElseThrow(() -> new InvoiceNotFoundException(
                            "Facture introuvable : " + invoiceId));

            if (!invoice.isDraft()) {
                throw new InvoiceRuleException(
                        "Seule une facture brouillon peut être validée.");
            }

            if (invoice.getTotalAmount().signum() <= 0) {
                throw new InvoiceRuleException(
                        "Impossible de valider une facture dont le total est nul.");
            }

            if (invoice.getTotalAmount().compareTo(
                    InvoiceCalculator.total(invoice.getLines())) != 0) {
                throw new InvoiceRuleException(
                        "Le total ne correspond pas à la somme des lignes.");
            }

            if (!invoiceRepo.markValidated(invoiceId, now())) {
                throw new InvoiceRuleException(
                        "Seule une facture brouillon peut être validée.");
            }

            return InvoiceDtoMapper.toDto(invoiceRepo.findById(invoiceId)
                    .orElseThrow(() -> new InvoiceNotFoundException(
                            "Facture introuvable : " + invoiceId)));
        });
    }

    @Override
    public void exportInvoice(Long invoiceId, Path outputPath) {
        requirePositive(invoiceId, "Invalid invoice ID.");
        if (outputPath == null) {
            throw new IllegalArgumentException("Invalid output path.");
        }

        InvoicePdfData invoice = invoiceRepo.findInvoicePdfData(invoiceId);
        if (invoice == null) {
            throw new InvoiceNotFoundException("Facture introuvable : " + invoiceId);
        }

        try {
            pdfService.generateInvoice(invoice, outputPath);
        } catch (IOException e) {
            throw new InvoiceException("Impossible d'écrire le fichier PDF : " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------------

    /** Current time without fractions: MySQL DATETIME would round them. */
    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }

    private static void requirePositive(Long id, String message) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(message);
        }
    }
}
