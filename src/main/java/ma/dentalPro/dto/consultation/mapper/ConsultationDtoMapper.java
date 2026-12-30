package ma.dentalPro.dto.consultation.mapper;

import ma.dentalPro.domain.consultation.Consultation;
import ma.dentalPro.domain.consultation.ConsultationAct;
import ma.dentalPro.domain.consultation.ProcedureItem;
import ma.dentalPro.dto.consultation.response.ConsultationActDto;
import ma.dentalPro.dto.consultation.response.ConsultationDto;
import ma.dentalPro.dto.consultation.response.ProcedureDto;
import java.util.List;

/** Converts consultation objects to DTOs. Static and stateless. */
public final class ConsultationDtoMapper {

    private ConsultationDtoMapper() {}

    public static ConsultationDto toDto(Consultation c) {
        return new ConsultationDto(c.id(), c.patientId(), c.patientName(), c.doctorId(), c.doctorName(),
                c.appointmentId(), c.date(), c.reason(), c.observations(), c.diagnosis(), c.status(),
                c.invoiceId(), c.acts().stream().map(ConsultationDtoMapper::toDto).toList(), c.total());
    }

    public static List<ConsultationDto> toDtos(List<Consultation> items) {
        return items.stream().map(ConsultationDtoMapper::toDto).toList();
    }

    public static ConsultationActDto toDto(ConsultationAct a) {
        return new ConsultationActDto(a.id(), a.procedureId(), a.label(), a.quantity(), a.price(),
                a.tooth(), a.remark(), a.amount());
    }

    public static ProcedureDto toDto(ProcedureItem p) {
        return new ProcedureDto(p.id(), p.label(), p.description(), p.price(), p.active());
    }

    public static List<ProcedureDto> toProcedureDtos(List<ProcedureItem> items) {
        return items.stream().map(ConsultationDtoMapper::toDto).toList();
    }
}
