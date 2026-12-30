package ma.dentalPro.domain.invoice;

import java.math.BigDecimal;

/**
 * Snapshot of one procedure at the time the invoice was generated.
 * Maps to the invoice_line table.
 */
public class InvoiceLine {

    private Long id;
    private Long invoiceId;
    private Long consultationProcedureId;
    private String label;
    private int quantity;
    private BigDecimal unitPrice;
    private BigDecimal lineAmount;

    public InvoiceLine() {
    }

    public InvoiceLine(
            Long id,
            Long invoiceId,
            Long consultationProcedureId,
            String label,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal lineAmount
    ) {
        this.id = id;
        this.invoiceId = invoiceId;
        this.consultationProcedureId = consultationProcedureId;
        this.label = label;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.lineAmount = lineAmount;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getInvoiceId() {
        return invoiceId;
    }

    public void setInvoiceId(Long invoiceId) {
        this.invoiceId = invoiceId;
    }

    public Long getConsultationProcedureId() {
        return consultationProcedureId;
    }

    public void setConsultationProcedureId(Long consultationProcedureId) {
        this.consultationProcedureId = consultationProcedureId;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public BigDecimal getLineAmount() {
        return lineAmount;
    }

    public void setLineAmount(BigDecimal lineAmount) {
        this.lineAmount = lineAmount;
    }
}
