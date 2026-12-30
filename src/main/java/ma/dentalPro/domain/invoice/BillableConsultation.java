package ma.dentalPro.domain.invoice;

import java.util.List;

/**
 * What the invoice module needs to know about a consultation: whether it is
 * validated, and the procedures performed (already as unsaved invoice lines).
 * The consultation module itself belongs to another team.
 */
public record BillableConsultation(
        Long id,
        boolean validated,
        List<InvoiceLine> procedures
) {

    public BillableConsultation {
        procedures = procedures == null ? List.of() : List.copyOf(procedures);
    }
}
