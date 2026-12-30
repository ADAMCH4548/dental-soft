package ma.dentalPro.service.analytics.api;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import ma.dentalPro.domain.analytics.DoctorRevenue;
import ma.dentalPro.domain.analytics.ProcedureRevenue;
import ma.dentalPro.dto.analytics.response.ActivityReport;
import ma.dentalPro.dto.analytics.response.RevenueReport;
import ma.dentalPro.dto.reference.Choice;

/**
 * Clinic statistics. Periods run from "from" to "to", both days included.
 * Revenue means the validated invoices, dated by their validation day. A null doctorId means the whole clinic.
 */
public interface AnalyticsService {
    RevenueReport revenue(LocalDate from, LocalDate to, Long doctorId);

    List<DoctorRevenue> revenueByDoctor(LocalDate from, LocalDate to, Long doctorId);

    List<ProcedureRevenue> topProcedures(LocalDate from, LocalDate to, Long doctorId, int limit);

    ActivityReport activity(LocalDate from, LocalDate to, Long doctorId);

    /** Writes the daily revenue of the period as a CSV file that Excel opens correctly. */
    void exportRevenueCsv(LocalDate from, LocalDate to, Long doctorId, Path path);

    List<Choice> doctors();
}
