package com.restraint.config;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Thread-safe Central Database Connection Provider for Restraint Obsession.
 * Loads configuration from db.properties or environment variables.
 */
public class DBConnection {

    private static final Logger LOGGER = Logger.getLogger(DBConnection.class.getName());

    private static String url = "jdbc:mysql://localhost:3306/restraint_obsession?useUnicode=true&characterEncoding=UTF-8&useSSL=false&allowPublicKeyRetrieval=true";
    private static String username = "root";
    private static String password = "";
    private static String driver = "com.mysql.jdbc.Driver";

    static {
        loadConfiguration();
        try {
            Class.forName(driver);
        } catch (ClassNotFoundException e) {
            // Also try modern driver class name if 8.x is used
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
                driver = "com.mysql.cj.jdbc.Driver";
            } catch (ClassNotFoundException ex) {
                LOGGER.log(Level.SEVERE, "MySQL JDBC Driver not found in classpath!", ex);
            }
        }
    }

    private static void loadConfiguration() {
        Properties props = new Properties();
        try (InputStream in = DBConnection.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) {
                props.load(in);
                if (props.getProperty("db.url") != null) {
                    url = props.getProperty("db.url").trim();
                }
                if (props.getProperty("db.username") != null) {
                    username = props.getProperty("db.username").trim();
                }
                if (props.getProperty("db.password") != null) {
                    password = props.getProperty("db.password").trim();
                }
                if (props.getProperty("db.driver") != null) {
                    driver = props.getProperty("db.driver").trim();
                }
            }
        } catch (Exception e) {
            LOGGER.log(Level.INFO, "db.properties not found on classpath, checking env/defaults: " + e.getMessage());
        }

        // Allow environment overrides
        String envUrl = System.getenv("DB_URL");
        if (envUrl != null && !envUrl.trim().isEmpty()) {
            url = envUrl.trim();
        }
        String envUser = System.getenv("DB_USERNAME");
        if (envUser == null || envUser.trim().isEmpty()) {
            envUser = System.getenv("DB_USER");
        }
        if (envUser != null && !envUser.trim().isEmpty()) {
            username = envUser.trim();
        }
        String envPass = System.getenv("DB_PASSWORD");
        if (envPass != null) {
            password = envPass.trim();
        }
        String envDriver = System.getenv("DB_DRIVER");
        if (envDriver != null && !envDriver.trim().isEmpty()) {
            driver = envDriver.trim();
        }
    }

    /**
     * Obtains a new database connection.
     * Caller is responsible for closing the connection (e.g. try-with-resources).
     * @return Connection to MySQL database
     * @throws SQLException if a database access error occurs
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, username, password);
    }

    /**
     * Safely closes a Connection.
     */
    public static void close(Connection conn) {
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException e) {
                LOGGER.log(Level.WARNING, "Error closing database connection", e);
            }
        }
    }

    /**
     * Tests database connectivity.
     * @return true if connection is successful, false otherwise.
     */
    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Database connection test failed: " + e.getMessage(), e);
            return false;
        }
    }
}
