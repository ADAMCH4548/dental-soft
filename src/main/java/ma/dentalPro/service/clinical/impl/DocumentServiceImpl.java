package ma.dentalPro.service.clinical.impl;

import ma.dentalPro.dto.clinic.ClinicInfo;
import java.util.function.Supplier;
import ma.dentalPro.domain.consultation.MedicalDocument;
import ma.dentalPro.repository.api.clinical.ConsultationRepo;
import ma.dentalPro.repository.api.clinical.DocumentRepo;
import ma.dentalPro.service.clinical.api.DocumentService;
import ma.dentalPro.service.shared.exception.BusinessRuleException;
import ma.dentalPro.service.shared.exception.ServiceException;
import ma.dentalPro.service.shared.pdf.PdfWriter;
import org.apache.pdfbox.pdmodel.PDDocument;

import java.awt.Color;
import java.io.IOException;
import ma.dentalPro.domain.enums.DocumentType;
import ma.dentalPro.dto.document.mapper.MedicalDocumentDtoMapper;
import ma.dentalPro.dto.document.request.CertificateRequest;
import ma.dentalPro.dto.document.request.PrescriptionRequest;
import ma.dentalPro.dto.document.response.MedicalDocumentDto;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static ma.dentalPro.service.shared.pdf.PdfWriter.HEADER_X;
import static ma.dentalPro.service.shared.pdf.PdfWriter.MARGIN;

public class DocumentServiceImpl implements DocumentService {
    private static final Color PRIMARY = new Color(30, 80, 120);
    private static final int MAX_REMARKS = 500;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final DocumentRepo documents;
    private final ConsultationRepo consultations;
    private final Supplier<ClinicInfo> clinic;

    public DocumentServiceImpl(DocumentRepo documents, ConsultationRepo consultations,
                               Supplier<ClinicInfo> clinic) {
        this.documents = documents;
        this.consultations = consultations;
        this.clinic = clinic;
    }

    public DocumentServiceImpl(DocumentRepo documents, ConsultationRepo consultations,
                               String clinicName, String clinicAddress, String clinicPhone) {
        this(documents, consultations, () -> new ClinicInfo(clinicName, clinicAddress, clinicPhone));
    }

    @Override public List<MedicalDocumentDto> findByConsultation(Long consultationId) {
        return MedicalDocumentDtoMapper.toDtos(documents.findByConsultation(consultationId));
    }

    @Override public void createPrescription(Long consultationId, Long doctorId, String content) {
        requireOwner(consultationId, doctorId);
        if (content == null || content.isBlank())
            throw new BusinessRuleException("L'ordonnance est vide.");
        if (content.strip().length() > PrescriptionFormatter.MAX_CONTENT)
            throw new BusinessRuleException("L'ordonnance est trop longue.");
        documents.insert(consultationId, DocumentType.PRESCRIPTION, content.strip(), 0);
    }

    @Override public void createPrescription(Long consultationId, Long doctorId, PrescriptionRequest request) {
        requireOwner(consultationId, doctorId);
        if (request == null) throw new BusinessRuleException("L'ordonnance est vide.");
        documents.insert(consultationId, DocumentType.PRESCRIPTION,
                PrescriptionFormatter.format(request.items()), 0);
    }

    @Override public void createCertificate(Long consultationId, Long doctorId, CertificateRequest request) {
        requireOwner(consultationId, doctorId);
        if (request == null) throw new BusinessRuleException("Le certificat est incomplet.");
        var restDays = request.restDays();
        var remarks = request.remarks() == null ? "" : request.remarks().strip();
        if (restDays < 0 || restDays > 90)
            throw new BusinessRuleException("Le repos doit être compris entre 0 et 90 jours.");
        if (remarks.length() > MAX_REMARKS)
            throw new BusinessRuleException("Les remarques dépassent " + MAX_REMARKS + " caractères.");
        documents.insert(consultationId, DocumentType.CERTIFICATE, remarks, restDays);
    }

    @Override public void exportPdf(Long documentId, Path outputPath) {
        var data = documents.findById(documentId)
                .orElseThrow(() -> new BusinessRuleException("Document introuvable."));
        try (var pdf = new PDDocument()) {
            try (var page = new PdfWriter(pdf)) {
                write(page, data);
            }
            pdf.save(outputPath.toFile());
        } catch (IOException e) {
            throw new ServiceException("Impossible d'écrire le fichier PDF : " + e.getMessage(), e);
        }
    }

    private void write(PdfWriter page, MedicalDocument data) throws IOException {
        var prescription = data.type() == DocumentType.PRESCRIPTION;
        page.logo();
        page.text(clinic.get().name(), true, 20, PRIMARY, HEADER_X);
        page.move(-18);
        page.paragraph(clinic.get().address() + "\nTéléphone : " + clinic.get().phone(), 9, HEADER_X);
        page.move(-30);
        page.text(prescription ? "ORDONNANCE" : "CERTIFICAT MÉDICAL", true, 22, PRIMARY, MARGIN);
        page.move(-22);
        page.text("N° " + data.reference(), false, 10, PRIMARY, MARGIN);
        page.move(-26);
        var birth = data.birthDate() == null ? "" : "\nNé(e) le : " + DATE.format(data.birthDate());
        page.paragraph(data.doctorName() + "\nDate : " + DATE.format(data.createdAt())
                + "\nPatient : " + data.patientName() + birth, 11, MARGIN);
        page.move(-24);
        if (prescription) {
            page.paragraph(data.content(), 12, MARGIN);
        } else {
            var day = DATE.format(data.consultationDate());
            var text = "Je soussigné, " + data.doctorName() + ", certifie avoir examiné "
                    + data.patientName() + " le " + day + ".";
            if (data.restDays() > 0) text += " Son état de santé nécessite un repos de "
                    + data.restDays() + " jour(s) à compter du " + day + ".";
            page.paragraph(text, 12, MARGIN);
            page.move(-10);
            page.paragraph(data.content(), 12, MARGIN);
            page.move(-10);
            page.paragraph("Certificat établi à la demande de l'intéressé(e) pour servir et valoir ce que de droit.",
                    11, MARGIN);
        }
        page.move(-50);
        page.paragraph("Signature et cachet :", 11, MARGIN + 320);
    }

    private void requireOwner(Long consultationId, Long doctorId) {
        var consultation = consultations.findById(consultationId)
                .orElseThrow(() -> new BusinessRuleException("Consultation introuvable."));
        if (!consultation.doctorId().equals(doctorId))
            throw new BusinessRuleException("Seul le médecin de la consultation peut créer ce document.");
    }
}
