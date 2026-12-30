package ma.dentalPro.dto.appointment.request;

import java.time.LocalDateTime;

public record AppointmentRequest(Long patientId, Long doctorId, LocalDateTime start,
                                 LocalDateTime end, String reason, String notes) {}
