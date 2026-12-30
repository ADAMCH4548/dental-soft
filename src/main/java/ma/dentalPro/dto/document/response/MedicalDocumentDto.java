package ma.dentalPro.dto.document.response;

import java.time.LocalDateTime;
import ma.dentalPro.domain.enums.DocumentType;

public record MedicalDocumentDto(Long id, String reference, DocumentType type, String content, int restDays,
                                 LocalDateTime createdAt) {}
