package ma.dentalPro.dto.consultation.request;

import java.math.BigDecimal;

/** price may be null: the catalogue price is then applied. */
public record ConsultationActRequest(Long procedureId, int quantity, BigDecimal price, String tooth, String remark) {}
