package clubmanagement.model.service.auth;

import clubmanagement.model.BusinessException;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Rules shared by every operation that creates or updates application
 * credentials.
 */
public final class Credentials {

    public static final int MIN_PASSWORD_LENGTH = 4;
    public static final int MAX_USERNAME_LENGTH = 50;

    private static final Pattern USERNAME_PATTERN =
            Pattern.compile("^[a-z0-9](?:[a-z0-9._-]*[a-z0-9])?$");

    private Credentials() {
    }

    /**
     * Usernames are global and case-insensitive: surrounding whitespace is
     * ignored and the value is stored in lower case.
     */
    public static String normalizeUsername(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }

    public static void validateUsername(String username) {
        String normalized = normalizeUsername(username);
        if (normalized.isEmpty()) {
            throw new BusinessException("El nombre de usuario es obligatorio.");
        }
        if (normalized.length() > MAX_USERNAME_LENGTH) {
            throw new BusinessException("El nombre de usuario no puede superar los "
                    + MAX_USERNAME_LENGTH + " caracteres.");
        }
        if (!USERNAME_PATTERN.matcher(normalized).matches()) {
            throw new BusinessException("El nombre de usuario solo puede contener letras minúsculas, "
                    + "números, puntos, guiones y guiones bajos.");
        }
    }

    public static void validatePassword(String password) {
        if (password == null || password.isBlank()
                || password.length() < MIN_PASSWORD_LENGTH) {
            throw new BusinessException("La contraseña debe tener al menos "
                    + MIN_PASSWORD_LENGTH + " caracteres.");
        }
    }
}
