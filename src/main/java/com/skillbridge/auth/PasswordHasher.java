package com.skillbridge.auth;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;

/**
 * PBKDF2-With-HMAC-SHA256 password hashing using only the JDK.
 * 120 000 iterations + a 16-byte random salt per user, so two users with the
 * same password (common here, since passwords are roll numbers) never share a hash.
 */
public final class PasswordHasher {
    public static final int ITERATIONS = 120_000;
    private static final int KEY_LENGTH = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() {
    }

    public static String newSalt() {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    public static String hash(String password, String salt, int iterations) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(),
                    Base64.getDecoder().decode(salt), iterations, KEY_LENGTH);
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return Base64.getEncoder().encodeToString(factory.generateSecret(spec).getEncoded());
        } catch (NoSuchAlgorithmException | InvalidKeySpecException exception) {
            throw new IllegalStateException("PBKDF2 unavailable in this JVM", exception);
        }
    }

    /** Constant-time-ish comparison to avoid leaking match length by timing. */
    public static boolean matches(String password, String salt, int iterations, String expectedHash) {
        String actual = hash(password, salt, iterations);
        if (actual.length() != expectedHash.length()) {
            return false;
        }
        int difference = 0;
        for (int i = 0; i < actual.length(); i++) {
            difference |= actual.charAt(i) ^ expectedHash.charAt(i);
        }
        return difference == 0;
    }
}
