package ma.dentalPro.domain.analytics;

import java.math.BigDecimal;

/** One procedure as invoiced on validated invoices: total quantity and amount. */
public record ProcedureRevenue(String label, int quantity, BigDecimal amount) {}
