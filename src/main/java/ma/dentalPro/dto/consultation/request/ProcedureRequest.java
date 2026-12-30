package ma.dentalPro.dto.consultation.request;

import java.math.BigDecimal;

/** id is null for a new procedure. */
public record ProcedureRequest(Long id, String label, String description, BigDecimal price, boolean active) {}
