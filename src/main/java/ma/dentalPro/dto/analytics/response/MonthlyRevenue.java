package ma.dentalPro.dto.analytics.response;

import java.math.BigDecimal;
import java.time.YearMonth;

public record MonthlyRevenue(YearMonth month, int invoiceCount, BigDecimal amount) {}
