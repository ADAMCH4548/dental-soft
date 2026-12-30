package ma.dentalPro.dto.document.mapper;

import ma.dentalPro.domain.consultation.MedicalDocument;
import ma.dentalPro.dto.document.response.MedicalDocumentDto;
import java.util.List;

/** Converts document objects to DTOs. Static and stateless. */
public final class MedicalDocumentDtoMapper {

    private MedicalDocumentDtoMapper() {}

    public static MedicalDocumentDto toDto(MedicalDocument d) {
        return new MedicalDocumentDto(d.id(), d.reference(), d.type(), d.content(), d.restDays(), d.createdAt());
    }

    public static List<MedicalDocumentDto> toDtos(List<MedicalDocument> items) {
        return items.stream().map(MedicalDocumentDtoMapper::toDto).toList();
    }
}
