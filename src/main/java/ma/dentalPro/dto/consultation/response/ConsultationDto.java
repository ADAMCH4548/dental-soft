package ma.dentalPro.dto.consultation.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import ma.dentalPro.domain.enums.ConsultationStatus;

public record ConsultationDto(Long id, Long patientId, String patientName, Long doctorId, String doctorName,
                              Long appointmentId, LocalDateTime date, String reason, String observations,
                              String diagnosis, ConsultationStatus status, Long invoiceId,
                              List<ConsultationActDto> acts, BigDecimal total) {
    public ConsultationDto withoutClinicalNotes() {
        return new ConsultationDto(id, patientId, patientName, doctorId, doctorName, appointmentId, date,
                reason, null, null, status, invoiceId, acts, total);
    }

    public boolean isOpen() {
        return status == ConsultationStatus.IN_PROGRESS;
    }
}
