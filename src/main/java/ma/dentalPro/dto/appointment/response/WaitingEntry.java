package ma.dentalPro.dto.appointment.response;

import java.time.LocalDateTime;

public record WaitingEntry(long id, long patientId, String patientName, long doctorId, String doctorName,
                           Long appointmentId, String reason, LocalDateTime arrivedAt,
                           LocalDateTime calledAt, boolean active, boolean acknowledged) {}
