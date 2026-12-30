package ma.dentalPro.service.clinical.impl;
import ma.dentalPro.repository.api.clinical.ConsultationRepo;
import ma.dentalPro.repository.api.clinical.DocumentRepo;
import ma.dentalPro.service.clinical.api.DocumentService;
import ma.dentalPro.service.shared.exception.BusinessRuleException;
import ma.dentalPro.domain.enums.DocumentType;
import ma.dentalPro.dto.document.mapper.MedicalDocumentDtoMapper;
import ma.dentalPro.dto.document.request.CertificateRequest;
import ma.dentalPro.dto.document.request.PrescriptionRequest;
import ma.dentalPro.dto.document.response.MedicalDocumentDto;
import java.util.List;

public class DocumentServiceImpl implements DocumentService {
    private static final int MAX_REMARKS = 500;
    private final DocumentRepo documents;
    private final ConsultationRepo consultations;

    public DocumentServiceImpl(DocumentRepo documents, ConsultationRepo consultations) {
        this.documents = documents;
        this.consultations = consultations;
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

    private void requireOwner(Long consultationId, Long doctorId) {
        var consultation = consultations.findById(consultationId)
                .orElseThrow(() -> new BusinessRuleException("Consultation introuvable."));
        if (!consultation.doctorId().equals(doctorId))
            throw new BusinessRuleException("Seul le médecin de la consultation peut créer ce document.");
    }
}
