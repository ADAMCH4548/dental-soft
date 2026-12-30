package ma.dentalPro.domain.appointment;

import java.time.LocalDateTime;

/** Values written when an appointment is booked or moved. */
public record AppointmentSlot(Long doctorId, LocalDateTime start, LocalDateTime end,
                              String reason, String notes) {}
