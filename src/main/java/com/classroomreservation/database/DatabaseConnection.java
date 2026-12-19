package com.classroomreservation.database;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Manages JDBC connections to the MySQL database using credentials loaded
 * from db.properties (separate configuration file).
 */
public final class DatabaseConnection {

    private static final String CONFIG_FILE = "/db.properties";
    private static final Properties PROPERTIES = new Properties();
    private static String url;
    private static String username;
    private static String password;

    static {
        loadConfiguration();
    }

    private DatabaseConnection() {
    }

    private static void loadConfiguration() {
        try (InputStream in = DatabaseConnection.class.getResourceAsStream(CONFIG_FILE)) {
            if (in == null) {
                throw new IllegalStateException("Database configuration file not found: " + CONFIG_FILE);
            }
            PROPERTIES.load(in);
            url = PROPERTIES.getProperty("db.url");
            username = PROPERTIES.getProperty("db.username");
            password = PROPERTIES.getProperty("db.password", "");

            // Explicitly load MySQL Connector/J driver
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load database configuration from " + CONFIG_FILE, e);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("MySQL JDBC Driver (Connector/J) not found on classpath.", e);
        }
    }

    /**
     * Opens and returns a new JDBC Connection to MySQL.
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, username, password);
    }

    /**
     * Tests whether a connection can be established cleanly.
     */
    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }
}
