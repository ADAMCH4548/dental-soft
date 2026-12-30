package ma.dentalPro.service.invoice.exception;

import ma.dentalPro.service.shared.exception.ServiceException;

/**
 * Base type for every error raised by the invoice module. It extends
 * ServiceException, so JdbcTransactionManager lets it through unchanged
 * and controllers can catch it like any other service error.
 */
public class InvoiceException extends ServiceException {

    private static final long serialVersionUID = 1L;

    public InvoiceException(String message) {
        super(message);
    }

    public InvoiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
