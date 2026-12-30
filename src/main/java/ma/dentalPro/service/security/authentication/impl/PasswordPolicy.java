package ma.dentalPro.service.security.authentication.impl;

/** Same rules as the login form, so an accepted password can always be used to log in. */
public final class PasswordPolicy {
    public static final String MESSAGE = "Le mot de passe doit contenir au moins 8 caractères, "
            + "avec une majuscule, une minuscule, un chiffre et un caractère spécial.";

    private PasswordPolicy() {}

    public static boolean accepts(String p) {
        return p != null && p.length() >= 8 && p.length() <= 128
                && p.chars().anyMatch(Character::isUpperCase)
                && p.chars().anyMatch(Character::isLowerCase)
                && p.chars().anyMatch(Character::isDigit)
                && p.chars().anyMatch(c -> !Character.isLetterOrDigit(c) && !Character.isWhitespace(c))
                && p.chars().noneMatch(Character::isISOControl);
    }
}
