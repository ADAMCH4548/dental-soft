package ma.dentalPro.dto.consultation.response;

import java.math.BigDecimal;

public record ProcedureDto(Long id, String label, String description, BigDecimal price, boolean active) {}
