package uni;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Password hashing helpers. New and upgraded passwords are stored as BCrypt
 * hashes; legacy plain-text passwords are still accepted once and then upgraded
 * by the login flow.
 */
public final class PasswordUtil {

    private PasswordUtil() {
    }

    public static String hash(String rawPassword) {
        return BCrypt.hashpw(rawPassword, BCrypt.gensalt(10));
    }

    public static boolean isHashed(String stored) {
        if (stored == null || stored.length() != 60) {
            return false;
        }
        return stored.startsWith("$2a$") || stored.startsWith("$2b$") || stored.startsWith("$2y$");
    }

    public static boolean verify(String rawPassword, String stored) {
        if (rawPassword == null || stored == null) {
            return false;
        }
        if (isHashed(stored)) {
            try {
                return BCrypt.checkpw(rawPassword, stored);
            } catch (RuntimeException ex) {
                return false;
            }
        }
        return stored.equals(rawPassword);
    }
}
