package ma.dentalPro.service.invoice.exception;

/**
 * A business rule prevents the operation (consultation not validated,
 * invoice already exists, invoice already validated, zero total, ...).
 * The message is safe to show to the user.
 */
public class InvoiceRuleException extends InvoiceException {

    private static final long serialVersionUID = 1L;

    public InvoiceRuleException(String message) {
        super(message);
    }
}
