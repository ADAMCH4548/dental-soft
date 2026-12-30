package ma.dentalPro.dto.appointment.response;

import ma.dentalPro.domain.enums.AppointmentStatus;
import java.time.LocalDateTime;

public record AppointmentDto(Long id, Long patientId, String patientName, Long doctorId, String doctorName,
                          LocalDateTime start, LocalDateTime end, String reason,
                          AppointmentStatus status, String notes, Long consultationId) {}
