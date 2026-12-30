package ma.dentalPro.service.invoice.exception;

/**
 * The connected user does not hold the privilege required for the operation.
 */
public class InvoiceAccessDeniedException extends InvoiceException {

    private static final long serialVersionUID = 1L;

    public InvoiceAccessDeniedException(String message) {
        super(message);
    }
}
