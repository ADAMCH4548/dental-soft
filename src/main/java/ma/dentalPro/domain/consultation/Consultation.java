package ma.dentalPro.domain.consultation;

import ma.dentalPro.domain.enums.ConsultationStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record Consultation(Long id, Long patientId, String patientName, Long doctorId, String doctorName,
                           Long appointmentId, LocalDateTime date, String reason, String observations,
                           String diagnosis, ConsultationStatus status, Long invoiceId,
                           List<ConsultationAct> acts) {
    public BigDecimal total() {
        return acts.stream().map(ConsultationAct::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public boolean isOpen() {
        return status == ConsultationStatus.IN_PROGRESS;
    }
}
