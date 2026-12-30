package ma.dentalPro.dto.consultation.response;

import java.math.BigDecimal;

public record ConsultationActDto(Long id, Long procedureId, String label, int quantity,
                                 BigDecimal price, String tooth, String remark, BigDecimal amount) {}
