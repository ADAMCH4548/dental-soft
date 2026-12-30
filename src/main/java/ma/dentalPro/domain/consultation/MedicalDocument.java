package ma.dentalPro.domain.consultation;

import ma.dentalPro.domain.enums.DocumentType;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** A prescription or certificate, with what is needed to print it. Never edited once created. */
public record MedicalDocument(Long id, Long consultationId, DocumentType type, String content, int restDays,
                              LocalDateTime createdAt, LocalDateTime consultationDate,
                              String patientName, LocalDate birthDate, String doctorName) {

    /** Number printed on the document, e.g. ORD-2026-000012 or CERT-2026-000013. */
    public String reference() {
        return reference(type, id, createdAt);
    }

    public static String reference(DocumentType type, Long id, LocalDateTime createdAt) {
        return (type == DocumentType.PRESCRIPTION ? "ORD" : "CERT")
                + "-" + createdAt.getYear() + "-" + String.format("%06d", id);
    }
}
