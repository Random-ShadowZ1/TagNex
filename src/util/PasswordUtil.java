package util;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import model.Role;
import model.User;

public final class PasswordUtil {
    private static final int ITERATIONS = 600_000;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordUtil() {
    }

    public static User createUser(String username, Role role, char[] password) {
        if (password.length < 8) {
            throw new IllegalArgumentException("Use at least eight characters.");
        }
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        byte[] passwordHash = hash(password, salt, ITERATIONS);
        return new User(username, role, passwordHash, salt, ITERATIONS);
    }

    public static boolean matches(char[] password, User user) {
        byte[] enteredHash = hash(password, user.getSalt(), user.getIterations());
        return MessageDigest.isEqual(enteredHash, user.getPasswordHash());
    }

    private static byte[] hash(char[] password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, 256);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return factory.generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Password hashing is unavailable.", e);
        } finally {
            spec.clearPassword();
        }
    }
}
