package com.restraintobsession.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.UUID;

/**
 * Cryptographically secure token and OTP generation and hashing.
 */
public class TokenUtil {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    /**
     * Generates a 6-digit numeric OTP (e.g. 100000 - 999999).
     */
    public static String generateNumericOtp() {
        int code = 100000 + SECURE_RANDOM.nextInt(900000);
        return String.valueOf(code);
    }

    /**
     * Generates a cryptographically secure random alphanumeric token (UUID-based).
     */
    public static String generateSecureToken() {
        return UUID.randomUUID().toString().replace("-", "") + Long.toHexString(SECURE_RANDOM.nextLong());
    }

    /**
     * Generates a cryptographically secure 12-character temporary password
     * containing uppercase, lowercase, digit, and special characters.
     */
    public static String generateTemporaryPassword() {
        String uppers = "ABCDEFGHJKLMNPQRSTUVWXYZ"; // exclude I, O
        String lowers = "abcdefghijkmnopqrstuvwxyz"; // exclude l
        String digits = "23456789";                  // exclude 0, 1
        String specials = "!@#$%&*";
        String all = uppers + lowers + digits + specials;

        char[] pwd = new char[12];
        pwd[0] = uppers.charAt(SECURE_RANDOM.nextInt(uppers.length()));
        pwd[1] = lowers.charAt(SECURE_RANDOM.nextInt(lowers.length()));
        pwd[2] = digits.charAt(SECURE_RANDOM.nextInt(digits.length()));
        pwd[3] = specials.charAt(SECURE_RANDOM.nextInt(specials.length()));

        for (int i = 4; i < pwd.length; i++) {
            pwd[i] = all.charAt(SECURE_RANDOM.nextInt(all.length()));
        }

        // Fisher-Yates shuffle
        for (int i = pwd.length - 1; i > 0; i--) {
            int j = SECURE_RANDOM.nextInt(i + 1);
            char temp = pwd[i];
            pwd[i] = pwd[j];
            pwd[j] = temp;
        }

        return new String(pwd);
    }

    /**
     * Produces a SHA-256 hash of the supplied value.
     */
    public static String sha256Hex(String value) {
        if (value == null) return null;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }
}
