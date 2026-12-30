package ma.dentalPro.service.invoice.exception;

/**
 * The requested invoice does not exist.
 */
public class InvoiceNotFoundException extends InvoiceException {

    private static final long serialVersionUID = 1L;

    public InvoiceNotFoundException(String message) {
        super(message);
    }
}
