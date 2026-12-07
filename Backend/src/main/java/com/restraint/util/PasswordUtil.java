package com.restraint.util;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Password utility using standard BCrypt algorithm.
 */
public class PasswordUtil {

    /**
     * Hashes a plain-text password using BCrypt with default 10 rounds.
     * @param plainTextPassword the password to hash
     * @return securely hashed string (e.g. $2a$10$...)
     */
    public static String hashPassword(String plainTextPassword) {
        if (plainTextPassword == null || plainTextPassword.trim().isEmpty()) {
            throw new IllegalArgumentException("Password cannot be empty");
        }
        return BCrypt.hashpw(plainTextPassword, BCrypt.gensalt(10));
    }

    /**
     * Verifies a plain-text password against a stored BCrypt hash.
     * @param plainTextPassword candidate password
     * @param storedHash stored BCrypt hash
     * @return true if password matches, false otherwise
     */
    public static boolean checkPassword(String plainTextPassword, String storedHash) {
        if (plainTextPassword == null || storedHash == null || storedHash.trim().isEmpty()) {
            return false;
        }
        try {
            if (storedHash.startsWith("$2a$") || storedHash.startsWith("$2b$") || storedHash.startsWith("$2y$")) {
                return BCrypt.checkpw(plainTextPassword, storedHash);
            }
            return plainTextPassword.equals(storedHash);
        } catch (Exception e) {
            return plainTextPassword.equals(storedHash);
        }
    }

    public static void main(String[] args) {
        String pwd = (args.length > 0) ? args[0] : "Admin@123";
        String hash = hashPassword(pwd);
        System.out.println("Password: " + pwd);
        System.out.println("BCrypt Hash: " + hash);
        System.out.println("Verification: " + checkPassword(pwd, hash));
    }
}
