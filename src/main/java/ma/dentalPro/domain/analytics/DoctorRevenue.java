package ma.dentalPro.domain.analytics;

import java.math.BigDecimal;

/** Validated invoices of the consultations carried out by one doctor. */
public record DoctorRevenue(Long doctorId, String doctorName, int invoiceCount, BigDecimal amount) {}
