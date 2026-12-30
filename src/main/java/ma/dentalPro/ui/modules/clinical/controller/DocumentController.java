package ma.dentalPro.ui.modules.clinical.controller;

import ma.dentalPro.dto.document.request.CertificateRequest;
import ma.dentalPro.dto.document.request.PrescriptionRequest;
import ma.dentalPro.dto.document.response.MedicalDocumentDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.clinical.api.DocumentService;
import java.util.List;
import static ma.dentalPro.ui.modules.clinical.controller.Privileges.*;

public class DocumentController {
    private final DocumentService service;

    public DocumentController(DocumentService service) { this.service = service; }

    public List<MedicalDocumentDto> findByConsultation(Long consultationId, UserPrincipal u) {
        require(u, CONSULTATION_MANAGE);
        return service.findByConsultation(consultationId);
    }

    public void createPrescription(Long consultationId, String content, UserPrincipal u) {
        require(u, CONSULTATION_MANAGE);
        service.createPrescription(consultationId, u.id(), content);
    }

    public void createPrescription(Long consultationId, PrescriptionRequest request, UserPrincipal u) {
        require(u, CONSULTATION_MANAGE);
        service.createPrescription(consultationId, u.id(), request);
    }

    public void createCertificate(Long consultationId, CertificateRequest request, UserPrincipal u) {
        require(u, CONSULTATION_MANAGE);
        service.createCertificate(consultationId, u.id(), request);
    }

    public void exportPdf(Long documentId, java.nio.file.Path path, UserPrincipal u) {
        require(u, CONSULTATION_MANAGE);
        service.exportPdf(documentId, path);
    }
}
