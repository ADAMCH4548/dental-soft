package ma.dentalPro.service.clinical.api;

import ma.dentalPro.dto.document.request.CertificateRequest;
import ma.dentalPro.dto.document.request.PrescriptionRequest;
import ma.dentalPro.dto.document.response.MedicalDocumentDto;
import java.util.List;

public interface DocumentService {
    List<MedicalDocumentDto> findByConsultation(Long consultationId);
    /** Free-text prescription (kept for older callers). */
    void createPrescription(Long consultationId, Long doctorId, String content);
    /** Prescription made of medication lines. */
    void createPrescription(Long consultationId, Long doctorId, PrescriptionRequest request);
    void createCertificate(Long consultationId, Long doctorId, CertificateRequest request);

    void exportPdf(Long documentId, java.nio.file.Path outputPath);
}
