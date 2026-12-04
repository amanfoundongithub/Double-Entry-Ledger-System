package com.ledger_core.ledger_core.v2.security;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * Hashes and verifies passwords, enforces the password policy and generates
 * temporary passwords.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
@Component
public class PasswordService {

    private static final int MIN_LENGTH = 10;
    private static final int MAX_LENGTH = 128;
    private static final String TEMP_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(12);
    private final SecureRandom random = new SecureRandom();
    private final String dummyHash = encoder.encode("not-a-real-password");

    /**
     * Hashes a password after checking it against the policy.
     *
     * @param rawPassword The plain-text password.
     * @return The BCrypt hash.
     * @throws IllegalArgumentException When the password violates the policy.
     */
    public String hash(String rawPassword) {
        validatePolicy(rawPassword);
        return encoder.encode(rawPassword);
    }

    /**
     * Checks a password against a stored hash.
     *
     * @param rawPassword The plain-text password.
     * @param hash        The stored hash.
     * @return True when they match.
     */
    public boolean matches(String rawPassword, String hash) {
        return rawPassword != null && hash != null && encoder.matches(rawPassword, hash);
    }

    /** Spends comparable time to a real check so unknown users cannot be told apart by latency. */
    public void burnCheck(String rawPassword) {
        encoder.matches(rawPassword == null ? "" : rawPassword, dummyHash);
    }

    /**
     * Generates a random password that satisfies the policy.
     *
     * @return A 14-character temporary password.
     */
    public String generateTemporaryPassword() {
        StringBuilder builder = new StringBuilder();
        // The alphabet lists its 48 letters first, so the leading character is always a letter.
        builder.append(TEMP_ALPHABET.charAt(random.nextInt(48)));
        for (int i = 0; i < 11; i++) {
            builder.append(TEMP_ALPHABET.charAt(random.nextInt(TEMP_ALPHABET.length())));
        }
        return builder.append(random.nextInt(10)).append(random.nextInt(10)).toString();
    }

    private void validatePolicy(String password) {
        if (password == null || password.length() < MIN_LENGTH || password.length() > MAX_LENGTH) {
            throw new IllegalArgumentException(
                    "Password must be between " + MIN_LENGTH + " and " + MAX_LENGTH + " characters");
        }
        boolean hasLetter = password.chars().anyMatch(Character::isLetter);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);
        if (!hasLetter || !hasDigit) {
            throw new IllegalArgumentException("Password must contain at least one letter and one digit");
        }
    }
}
