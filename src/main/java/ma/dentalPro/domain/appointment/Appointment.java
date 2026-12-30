package ma.dentalPro.domain.appointment;

import ma.dentalPro.domain.enums.AppointmentStatus;
import java.time.LocalDateTime;

/** consultationId is null while no consultation was started from this appointment. */
public record Appointment(Long id, Long patientId, String patientName, Long doctorId, String doctorName,
                          LocalDateTime start, LocalDateTime end, String reason,
                          AppointmentStatus status, String notes, Long consultationId) {}
