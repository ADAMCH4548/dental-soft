package ma.dentalPro.domain.consultation;

import java.math.BigDecimal;

/** One entry of the dental procedure catalogue. */
public record ProcedureItem(Long id, String label, String description, BigDecimal price, boolean active) {}
