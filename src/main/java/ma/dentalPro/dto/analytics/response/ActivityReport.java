package ma.dentalPro.dto.analytics.response;

import java.time.LocalDate;

/** Activity between two dates, both included. newPatients is null when not available for the view. */
public record ActivityReport(LocalDate from, LocalDate to, int plannedAppointments, int cancelledAppointments,
                             int validatedConsultations, Integer newPatients) {

    /** Share of cancelled appointments among all appointments of the period, between 0 and 1. */
    public double cancellationRate() {
        var all = plannedAppointments + cancelledAppointments;
        return all == 0 ? 0 : (double) cancelledAppointments / all;
    }
}
