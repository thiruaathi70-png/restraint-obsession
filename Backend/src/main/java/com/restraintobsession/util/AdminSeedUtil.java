package com.restraintobsession.util;

import com.restraintobsession.config.DBConfig;
import com.restraintobsession.dao.UserDAO;
import com.restraintobsession.model.User;
import com.restraintobsession.security.PasswordUtil;
import java.sql.Connection;

/**
 * Secure Administrator Account Provisioning Utility.
 * Allows administrators to be provisioned via command line with BCrypt hashing,
 * preventing hardcoded passwords in scripts and repositories.
 *
 * Usage:
 * java -cp "build/web/WEB-INF/classes;build/web/WEB-INF/lib/*;lib/*" \
 *   com.restraintobsession.util.AdminSeedUtil admin@restraintobsession.org "System Administrator" "YourSecurePassword123!"
 */
public class AdminSeedUtil {

    public static void main(String[] args) {
        if (args.length < 3) {
            System.out.println("Usage: java com.restraintobsession.util.AdminSeedUtil <email> <full_name> <password>");
            System.exit(1);
        }

        String email = args[0].trim().toLowerCase();
        String fullName = args[1].trim();
        String password = args[2];

        if (password.length() < 8) {
            System.err.println("Error: Password must be at least 8 characters long.");
            System.exit(1);
        }

        try {
            UserDAO userDAO = new UserDAO();
            User existing = userDAO.findByEmail(email);

            String hash = PasswordUtil.hashPassword(password);

            if (existing != null) {
                System.out.println("Updating existing account (" + email + ") to active administrator...");
                userDAO.updatePassword(existing.getUserId(), hash);
                userDAO.updateAccountStatus(existing.getUserId(), "ACTIVE");
                System.out.println("Administrator credentials updated successfully.");
            } else {
                System.out.println("Creating new administrator account (" + email + ")...");
                User admin = new User();
                admin.setEmail(email);
                admin.setFullName(fullName);
                admin.setPasswordHash(hash);
                admin.setRole("ADMIN");
                admin.setAccountStatus("ACTIVE");
                admin.setEmailVerified(true);

                try (Connection conn = DBConfig.getConnection()) {
                    long id = userDAO.create(admin, conn);
                    if (id > 0) {
                        System.out.println("Administrator account created successfully! User ID: " + id);
                    } else {
                        System.err.println("Failed to insert administrator record.");
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error provisioning administrator: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
