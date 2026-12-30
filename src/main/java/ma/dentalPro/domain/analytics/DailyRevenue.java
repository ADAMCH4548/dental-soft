package ma.dentalPro.domain.analytics;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Validated invoices of one day: how many and for how much. */
public record DailyRevenue(LocalDate day, int invoiceCount, BigDecimal amount) {}
