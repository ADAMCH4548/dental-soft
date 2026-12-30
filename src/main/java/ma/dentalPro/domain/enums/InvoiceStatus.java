package ma.dentalPro.domain.enums;

/**
 * Lifecycle of an invoice. Payments are not tracked in the MVP.
 * Must match the invoice.status ENUM in schema.sql.
 */
public enum InvoiceStatus {
    DRAFT,
    VALIDATED
}
