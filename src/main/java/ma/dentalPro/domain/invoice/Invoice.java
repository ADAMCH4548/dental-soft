package ma.dentalPro.domain.invoice;

import ma.dentalPro.domain.enums.InvoiceStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Billing document generated from a validated consultation.
 * Maps to the invoice table; its lines come from invoice_line.
 */
public class Invoice {

    private Long id;
    private String number;
    private Long consultationId;
    private LocalDateTime invoiceDate;
    private BigDecimal totalAmount;
    private InvoiceStatus status;
    private Long authorId;
    private LocalDateTime validatedAt;
    private final List<InvoiceLine> lines = new ArrayList<>();

    public Invoice() {
    }

    public Invoice(
            Long id,
            String number,
            Long consultationId,
            LocalDateTime invoiceDate,
            BigDecimal totalAmount,
            InvoiceStatus status,
            Long authorId,
            LocalDateTime validatedAt,
            List<InvoiceLine> lines
    ) {
        this.id = id;
        this.number = number;
        this.consultationId = consultationId;
        this.invoiceDate = invoiceDate;
        this.totalAmount = totalAmount;
        this.status = status;
        this.authorId = authorId;
        this.validatedAt = validatedAt;
        replaceLines(lines);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNumber() {
        return number;
    }

    public void setNumber(String number) {
        this.number = number;
    }

    public Long getConsultationId() {
        return consultationId;
    }

    public void setConsultationId(Long consultationId) {
        this.consultationId = consultationId;
    }

    public LocalDateTime getInvoiceDate() {
        return invoiceDate;
    }

    public void setInvoiceDate(LocalDateTime invoiceDate) {
        this.invoiceDate = invoiceDate;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public InvoiceStatus getStatus() {
        return status;
    }

    public void setStatus(InvoiceStatus status) {
        this.status = status;
    }

    public Long getAuthorId() {
        return authorId;
    }

    public void setAuthorId(Long authorId) {
        this.authorId = authorId;
    }

    public LocalDateTime getValidatedAt() {
        return validatedAt;
    }

    public void setValidatedAt(LocalDateTime validatedAt) {
        this.validatedAt = validatedAt;
    }

    /** Read-only view; use {@link #addLine(InvoiceLine)} or {@link #setLines(List)}. */
    public List<InvoiceLine> getLines() {
        return Collections.unmodifiableList(lines);
    }

    public void setLines(List<InvoiceLine> newLines) {
        replaceLines(newLines);
    }

    private void replaceLines(List<InvoiceLine> newLines) {
        lines.clear();

        if (newLines != null) {
            newLines.stream()
                    .filter(line -> line != null)
                    .forEach(lines::add);
        }
    }

    public void addLine(InvoiceLine line) {
        if (line != null) {
            lines.add(line);
        }
    }

    public boolean isDraft() {
        return status == InvoiceStatus.DRAFT;
    }

    public boolean isValidated() {
        return status == InvoiceStatus.VALIDATED;
    }
}
