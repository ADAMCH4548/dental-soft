package ma.dentalPro.service.shared.exception;

/** A business rule prevents the operation; the message can be shown to the user. */
public class BusinessRuleException extends ServiceException {
    public BusinessRuleException(String message) { super(message); }
}
