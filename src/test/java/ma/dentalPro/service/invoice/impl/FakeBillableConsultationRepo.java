package ma.dentalPro.service.invoice.impl;

import ma.dentalPro.domain.invoice.BillableConsultation;
import ma.dentalPro.domain.invoice.InvoiceCalculator;
import ma.dentalPro.domain.invoice.InvoiceLine;
import ma.dentalPro.repository.api.invoice.BillableConsultationRepo;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** In-memory BillableConsultationRepo that records which rows were locked. */
public class FakeBillableConsultationRepo implements BillableConsultationRepo {

    public final Map<Long, BillableConsultation> consultations = new HashMap<>();
    public final List<Long> lockedIds = new ArrayList<>();

    public FakeBillableConsultationRepo add(BillableConsultation consultation) {
        consultations.put(consultation.id(), consultation);
        return this;
    }

    /** Convenience: a consultation with the given (quantity, unit price) procedures. */
    public static BillableConsultation consultation(
            long id, boolean validated, Object... quantityAndPricePairs) {

        List<InvoiceLine> lines = new ArrayList<>();

        for (int i = 0; i < quantityAndPricePairs.length; i += 2) {
            lines.add(InvoiceCalculator.buildLine(
                    (long) (i / 2 + 1),
                    "Procedure " + (i / 2 + 1),
                    (Integer) quantityAndPricePairs[i],
                    new BigDecimal((String) quantityAndPricePairs[i + 1])));
        }

        return new BillableConsultation(id, validated, lines);
    }

    @Override
    public Optional<BillableConsultation> findByIdForUpdate(Long consultationId) {
        lockedIds.add(consultationId);
        return Optional.ofNullable(consultations.get(consultationId));
    }
}
