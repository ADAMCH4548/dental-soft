package ma.dentalPro.repository.api.analytics;

import java.time.LocalDateTime;
import java.util.List;
import ma.dentalPro.domain.analytics.ActivityCounts;
import ma.dentalPro.domain.analytics.DailyRevenue;
import ma.dentalPro.domain.analytics.DoctorRevenue;
import ma.dentalPro.domain.analytics.ProcedureRevenue;

/**
 * Read-only aggregates. Every period is [from, to): from included, to excluded.
 * A null doctorId means the whole clinic. Only validated invoices count as revenue.
 */
public interface AnalyticsRepo {
    /** Days that have at least one validated invoice, oldest first. */
    List<DailyRevenue> revenueByDay(LocalDateTime from, LocalDateTime to, Long doctorId);

    /** One row per doctor with at least one validated invoice, biggest amount first. */
    List<DoctorRevenue> revenueByDoctor(LocalDateTime from, LocalDateTime to, Long doctorId);

    /** The procedures that brought in the most, biggest amount first. */
    List<ProcedureRevenue> revenueByProcedure(LocalDateTime from, LocalDateTime to, Long doctorId, int limit);

    ActivityCounts activity(LocalDateTime from, LocalDateTime to, Long doctorId);
}
