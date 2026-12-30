package ma.dentalPro.dto.analytics.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import ma.dentalPro.domain.analytics.DailyRevenue;

/**
 * Invoiced revenue (validated invoices) between two dates, both included.
 * days holds every day of the period, with 0 for days without invoice; months likewise.
 * bestDay is null when nothing was invoiced.
 */
public record RevenueReport(LocalDate from, LocalDate to, BigDecimal total, int invoiceCount,
                            BigDecimal averageInvoice, LocalDate bestDay, BigDecimal bestDayAmount,
                            List<DailyRevenue> days, List<MonthlyRevenue> months) {}
