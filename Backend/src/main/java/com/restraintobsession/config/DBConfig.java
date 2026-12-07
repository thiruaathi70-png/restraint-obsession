package com.restraintobsession.config;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Thread-safe Central Database Connection Provider for Restraint Obsession.
 * Automatically loads settings from db.properties or environment variables.
 */
public class DBConfig {

    private static final Logger LOGGER = Logger.getLogger(DBConfig.class.getName());

    private static String url = "jdbc:mysql://localhost:3306/restraint_obsession?useUnicode=true&characterEncoding=UTF-8&useSSL=false&allowPublicKeyRetrieval=true";
    private static String username = "root";
    private static String password = "";
    private static String driver = "com.mysql.jdbc.Driver";

    // SMTP Config
    private static String smtpHost = "";
    private static String smtpPort = "587";
    private static String smtpUsername = "";
    private static String smtpPassword = "";
    private static String smtpFrom = "support@restraintobsession.org";
    private static boolean smtpAuth = true;
    private static boolean smtpStarttls = true;
    private static boolean smtpMock = false;

    // Application URL & OTP Policy Config
    private static String appBaseUrl = "";
    private static int otpExpiryMinutes = 5;
    private static int otpMaxAttempts = 5;
    private static int otpResendCooldownSeconds = 60;
    private static int otpRateLimitMaxRequests = 5;
    private static int otpRateLimitWindowMinutes = 15;

    static {
        loadConfiguration();
        try {
            Class.forName(driver);
            LOGGER.info("MySQL JDBC Driver initialized: " + driver);
        } catch (ClassNotFoundException e) {
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
                driver = "com.mysql.cj.jdbc.Driver";
                LOGGER.info("MySQL JDBC Driver initialized: com.mysql.cj.jdbc.Driver");
            } catch (ClassNotFoundException ex) {
                LOGGER.log(Level.SEVERE, "MySQL JDBC Driver not found in classpath!", ex);
            }
        }
    }

    private static void loadConfiguration() {
        Properties props = new Properties();
        try (InputStream in = DBConfig.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) {
                props.load(in);
                if (props.getProperty("db.url") != null && !props.getProperty("db.url").trim().isEmpty()) {
                    url = props.getProperty("db.url").trim();
                }
                if (props.getProperty("db.username") != null) {
                    username = props.getProperty("db.username").trim();
                }
                if (props.getProperty("db.password") != null) {
                    password = props.getProperty("db.password").trim();
                }
                if (props.getProperty("db.driver") != null && !props.getProperty("db.driver").trim().isEmpty()) {
                    driver = props.getProperty("db.driver").trim();
                }

                if (props.getProperty("smtp.host") != null) smtpHost = props.getProperty("smtp.host").trim();
                if (props.getProperty("smtp.port") != null) smtpPort = props.getProperty("smtp.port").trim();
                if (props.getProperty("smtp.username") != null) smtpUsername = props.getProperty("smtp.username").trim();
                if (props.getProperty("smtp.password") != null) smtpPassword = props.getProperty("smtp.password").trim();
                if (props.getProperty("smtp.from") != null) smtpFrom = props.getProperty("smtp.from").trim();
                if (props.getProperty("smtp.auth") != null) smtpAuth = Boolean.parseBoolean(props.getProperty("smtp.auth").trim());
                if (props.getProperty("smtp.starttls") != null) smtpStarttls = Boolean.parseBoolean(props.getProperty("smtp.starttls").trim());
                if (props.getProperty("smtp.mock") != null) smtpMock = Boolean.parseBoolean(props.getProperty("smtp.mock").trim());

                if (props.getProperty("app.baseUrl") != null) appBaseUrl = props.getProperty("app.baseUrl").trim();
                otpExpiryMinutes = parsePositiveInt(props.getProperty("otp.expiryMinutes"), otpExpiryMinutes);
                otpMaxAttempts = parsePositiveInt(props.getProperty("otp.maxAttempts"), otpMaxAttempts);
                otpResendCooldownSeconds = parsePositiveInt(props.getProperty("otp.resendCooldownSeconds"), otpResendCooldownSeconds);
                otpRateLimitMaxRequests = parsePositiveInt(props.getProperty("otp.rateLimitMaxRequests"), otpRateLimitMaxRequests);
                otpRateLimitWindowMinutes = parsePositiveInt(props.getProperty("otp.rateLimitWindowMinutes"), otpRateLimitWindowMinutes);
            }
        } catch (Exception e) {
            LOGGER.log(Level.INFO, "db.properties not found on classpath, falling back to defaults: " + e.getMessage());
        }

        // Environment variable overrides
        String envUrl = System.getenv("DB_URL");
        if (envUrl != null && !envUrl.trim().isEmpty()) url = envUrl.trim();

        String envUser = System.getenv("DB_USERNAME");
        if (envUser == null) envUser = System.getenv("DB_USER"); // backwards-compatible alias
        if (envUser != null) username = envUser.trim();

        String envPass = System.getenv("DB_PASSWORD");
        if (envPass != null) password = envPass.trim();

        String envSmtpHost = System.getenv("SMTP_HOST");
        if (envSmtpHost != null) smtpHost = envSmtpHost.trim();

        String envSmtpUser = System.getenv("SMTP_USERNAME");
        if (envSmtpUser == null) envSmtpUser = System.getenv("SMTP_USER");
        if (envSmtpUser != null) smtpUsername = envSmtpUser.trim();

        String envSmtpPass = System.getenv("SMTP_PASSWORD");
        if (envSmtpPass != null) smtpPassword = envSmtpPass.trim();

        String envSmtpPort = System.getenv("SMTP_PORT");
        if (envSmtpPort != null && !envSmtpPort.trim().isEmpty()) smtpPort = envSmtpPort.trim();

        String envSmtpFrom = System.getenv("SMTP_FROM");
        if (envSmtpFrom != null && !envSmtpFrom.trim().isEmpty()) smtpFrom = envSmtpFrom.trim();

        String envSmtpAuth = System.getenv("SMTP_AUTH");
        if (envSmtpAuth != null) smtpAuth = Boolean.parseBoolean(envSmtpAuth.trim());

        String envSmtpStarttls = System.getenv("SMTP_STARTTLS");
        if (envSmtpStarttls != null) smtpStarttls = Boolean.parseBoolean(envSmtpStarttls.trim());

        String envSmtpMock = System.getenv("SMTP_MOCK");
        if (envSmtpMock == null) envSmtpMock = System.getenv("APP_DEV_MODE");
        if (envSmtpMock != null) smtpMock = Boolean.parseBoolean(envSmtpMock.trim());

        String envAppBaseUrl = System.getenv("APP_BASE_URL");
        if (envAppBaseUrl != null && !envAppBaseUrl.trim().isEmpty()) appBaseUrl = envAppBaseUrl.trim();
        otpExpiryMinutes = parsePositiveInt(System.getenv("OTP_EXPIRY_MINUTES"), otpExpiryMinutes);
        otpMaxAttempts = parsePositiveInt(System.getenv("OTP_MAX_ATTEMPTS"), otpMaxAttempts);
        otpResendCooldownSeconds = parsePositiveInt(System.getenv("OTP_RESEND_COOLDOWN_SECONDS"), otpResendCooldownSeconds);
        otpRateLimitMaxRequests = parsePositiveInt(System.getenv("OTP_RATE_LIMIT_MAX_REQUESTS"), otpRateLimitMaxRequests);
        otpRateLimitWindowMinutes = parsePositiveInt(System.getenv("OTP_RATE_LIMIT_WINDOW_MINUTES"), otpRateLimitWindowMinutes);
    }

    private static int parsePositiveInt(String val, int fallback) {
        if (val == null || val.trim().isEmpty()) return fallback;
        try {
            int parsed = Integer.parseInt(val.trim());
            return parsed > 0 ? parsed : fallback;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, username, password);
    }

    public static String getUrl() { return url; }
    public static String getUsername() { return username; }
    public static String getDriver() { return driver; }

    public static String getSmtpHost() { return smtpHost; }
    public static String getSmtpPort() { return smtpPort; }
    public static String getSmtpUsername() { return smtpUsername; }
    public static String getSmtpPassword() { return smtpPassword; }
    public static String getSmtpFrom() { return smtpFrom; }
    public static boolean isSmtpAuth() { return smtpAuth; }
    public static boolean isSmtpStarttls() { return smtpStarttls; }
    public static boolean isSmtpMock() { return smtpMock; }

    public static String getAppBaseUrl() { return appBaseUrl; }
    public static String resolveAppBaseUrl(String requestFallback) {
        if (appBaseUrl != null && !appBaseUrl.trim().isEmpty()) {
            String trimmed = appBaseUrl.trim();
            return trimmed.endsWith("/") ? trimmed.substring(0, trimmed.length() - 1) : trimmed;
        }
        if (requestFallback != null && !requestFallback.trim().isEmpty()) {
            String trimmed = requestFallback.trim();
            return trimmed.endsWith("/") ? trimmed.substring(0, trimmed.length() - 1) : trimmed;
        }
        return "http://localhost:8080/Restraint_Obsession_FullStack";
    }
    public static int getOtpExpiryMinutes() { return otpExpiryMinutes; }
    public static int getOtpMaxAttempts() { return otpMaxAttempts; }
    public static int getOtpResendCooldownSeconds() { return otpResendCooldownSeconds; }
    public static int getOtpRateLimitMaxRequests() { return otpRateLimitMaxRequests; }
    public static int getOtpRateLimitWindowMinutes() { return otpRateLimitWindowMinutes; }
}
