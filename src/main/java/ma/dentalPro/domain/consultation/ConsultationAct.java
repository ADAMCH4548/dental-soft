package ma.dentalPro.domain.consultation;

import java.math.BigDecimal;

/** A procedure performed during a consultation (label and price are copies). */
public record ConsultationAct(Long id, Long procedureId, String label, int quantity,
                              BigDecimal price, String tooth, String remark) {
    public BigDecimal amount() {
        return price.multiply(BigDecimal.valueOf(quantity));
    }
}
