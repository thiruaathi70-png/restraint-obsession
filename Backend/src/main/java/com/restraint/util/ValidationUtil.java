package com.restraint.util;

import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Utility for input validation, sanitization, and security checks.
 */
public class ValidationUtil {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );

    private static final Pattern PHONE_PATTERN = Pattern.compile(
            "^(\\+?[0-9]{1,4}[\\s-]?)?[0-9]{10,12}$"
    );

    public static final Set<String> ALLOWED_GENDERS = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList("Male", "Female", "Other", "Prefer not to say"))
    );

    /**
     * Result holder for date-of-birth age validation.
     */
    public static class AgeValidationResult {
        private final boolean valid;
        private final String errorMessage;
        private final LocalDate birthDate;
        private final int completedAge;

        public AgeValidationResult(boolean valid, String errorMessage, LocalDate birthDate, int completedAge) {
            this.valid = valid;
            this.errorMessage = errorMessage;
            this.birthDate = birthDate;
            this.completedAge = completedAge;
        }

        public boolean isValid() { return valid; }
        public String getErrorMessage() { return errorMessage; }
        public LocalDate getBirthDate() { return birthDate; }
        public int getCompletedAge() { return completedAge; }
    }

    /**
     * Checks if email format is valid.
     */
    public static boolean isValidEmail(String email) {
        if (email == null) return false;
        return EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    /**
     * Checks if phone format is valid. Empty phone is considered valid if optional.
     */
    public static boolean isValidPhone(String phone) {
        if (phone == null || phone.trim().isEmpty()) return true;
        return PHONE_PATTERN.matcher(phone.trim().replaceAll("[\\s()-]", "")).matches();
    }

    /**
     * Checks password strength: minimum 6 characters.
     */
    public static boolean isValidPassword(String password) {
        return password != null && password.length() >= 6;
    }

    /**
     * Validates gender strictly against allowed options:
     * Male, Female, Other, Prefer not to say.
     * Empty or unconfigured values are strictly rejected.
     */
    public static boolean isValidGender(String gender) {
        if (gender == null || gender.trim().isEmpty()) {
            return false;
        }
        return ALLOWED_GENDERS.contains(gender.trim());
    }

    /**
     * Validates date of birth against today's date for minimum age 18.
     * Rejects empty dates, unparseable dates, future dates, and age < 18.
     */
    public static AgeValidationResult validateDob(String dobStr) {
        return validateDob(dobStr, LocalDate.now(), 18);
    }

    /**
     * Validates date of birth against today's date for a specified minimum age.
     */
    public static AgeValidationResult validateDob(String dobStr, int minAge) {
        return validateDob(dobStr, LocalDate.now(), minAge);
    }

    /**
     * Validates date of birth against a specific reference date (useful for boundary testing).
     */
    public static AgeValidationResult validateDob(String dobStr, LocalDate referenceDate) {
        return validateDob(dobStr, referenceDate, 18);
    }

    /**
     * Role-specific DOB validation: COUNSELOR requires 25+, MEMBER requires 18+.
     */
    public static AgeValidationResult validateDobForRole(String dobStr, String role, LocalDate referenceDate) {
        int minAge = "COUNSELOR".equalsIgnoreCase(role != null ? role.trim() : "") ? 25 : 18;
        return validateDob(dobStr, referenceDate, minAge);
    }

    /**
     * Validates date of birth against a specific reference date and minimum age.
     * Uses LocalDate and Period to accurately handle birthdays not yet occurred in the current year.
     */
    public static AgeValidationResult validateDob(String dobStr, LocalDate referenceDate, int minAge) {
        if (isEmpty(dobStr)) {
            return new AgeValidationResult(false, "Date of birth is required.", null, 0);
        }
        LocalDate birthDate;
        try {
            birthDate = LocalDate.parse(dobStr.trim(), DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (DateTimeParseException e) {
            return new AgeValidationResult(false, "Invalid date of birth format. Please use YYYY-MM-DD.", null, 0);
        }

        if (referenceDate == null) {
            referenceDate = LocalDate.now();
        }

        if (birthDate.isAfter(referenceDate)) {
            return new AgeValidationResult(false, "Date of birth cannot be in the future.", birthDate, 0);
        }

        // Calculate completed age accurately accounting for birthday occurrence in the current year
        Period period = Period.between(birthDate, referenceDate);
        int completedAge = period.getYears();

        if (completedAge < minAge) {
            String msg = minAge == 25
                    ? "Sorry, counselors must be at least 25 years old to register."
                    : "Sorry, you must be at least " + minAge + " years old to register.";
            return new AgeValidationResult(false, msg, birthDate, completedAge);
        }

        return new AgeValidationResult(true, null, birthDate, completedAge);
    }

    /**
     * Sanitizes strings to prevent basic HTML/XSS injection.
     */
    public static String sanitize(String input) {
        if (input == null) return null;
        return input.replace("&", "&amp;")
                    .replace("<", "&lt;")
                    .replace(">", "&gt;")
                    .replace("\"", "&quot;")
                    .replace("'", "&#x27;");
    }

    /**
     * Checks if a string is null or blank.
     */
    public static boolean isEmpty(String str) {
        return str == null || str.trim().isEmpty();
    }

    /**
     * Safely parses an integer with a default fallback.
     */
    public static int parseInt(String val, int defaultVal) {
        if (val == null) return defaultVal;
        try {
            return Integer.parseInt(val.trim());
        } catch (NumberFormatException e) {
            return defaultVal;
        }
    }
}
