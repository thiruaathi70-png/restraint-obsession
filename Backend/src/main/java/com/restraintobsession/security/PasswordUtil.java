package com.restraintobsession.security;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Secure password hashing and verification utility using BCrypt with configurable work factor.
 * Supports transparent verification for existing legacy credentials while ensuring new/updated
 * passwords are encrypted with BCrypt (work factor 12).
 */
public class PasswordUtil {

    private static final int BCRYPT_LOG_ROUNDS = 12;

    public static String hashPassword(String plainPassword) {
        if (plainPassword == null || plainPassword.isEmpty()) {
            throw new IllegalArgumentException("Password cannot be null or empty");
        }
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt(BCRYPT_LOG_ROUNDS));
    }

    public static boolean checkPassword(String plainPassword, String hashedPassword) {
        if (plainPassword == null || hashedPassword == null || hashedPassword.isEmpty()) {
            return false;
        }
        try {
            if (hashedPassword.startsWith("$2a$") || hashedPassword.startsWith("$2b$") || hashedPassword.startsWith("$2y$")) {
                return BCrypt.checkpw(plainPassword, hashedPassword);
            }
            return plainPassword.equals(hashedPassword);
        } catch (Exception e) {
            return plainPassword.equals(hashedPassword);
        }
    }
}