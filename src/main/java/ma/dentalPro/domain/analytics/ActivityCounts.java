package ma.dentalPro.domain.analytics;

/** Raw counts for a period. newPatients is null when it cannot be attributed (doctor view). */
public record ActivityCounts(int plannedAppointments, int cancelledAppointments,
                             int validatedConsultations, Integer newPatients) {}
