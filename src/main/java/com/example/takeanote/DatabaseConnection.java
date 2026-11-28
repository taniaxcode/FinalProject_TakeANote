package com.example.takeanote;

import java.io.InputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DatabaseConnection {

    private static final boolean DEMO_MODE = DemoMode.isEnabled();
    private static final String DEMO_URL = "jdbc:h2:mem:takeanote;MODE=PostgreSQL;DB_CLOSE_DELAY=-1";
    private static final Properties LOCAL_PROPERTIES = loadLocalProperties();
    private static boolean demoDatabaseInitialized;

    private static Properties loadLocalProperties() {
        Properties properties = new Properties();
        try (InputStream input = DatabaseConnection.class
                .getClassLoader()
                .getResourceAsStream("db.properties")) {
            if (input != null) {
                properties.load(input);
            }
        } catch (IOException e) {
            throw new ExceptionInInitializerError("No se pudo leer db.properties: " + e.getMessage());
        }
        return properties;
    }

    private static String setting(String environmentVariable, String propertyName) {
        String value = System.getenv(environmentVariable);
        if (value == null || value.isBlank()) {
            value = System.getProperty(environmentVariable);
        }
        if (value == null || value.isBlank()) {
            value = LOCAL_PROPERTIES.getProperty(propertyName);
        }
        return value;
    }

    public static boolean isDemoMode() {
        return DEMO_MODE;
    }

    public static synchronized Connection getConnection() throws SQLException {
        if (DEMO_MODE) {
            Connection connection = DriverManager.getConnection(DEMO_URL);
            if (!demoDatabaseInitialized) {
                try {
                    DemoDatabase.initialize(connection);
                    demoDatabaseInitialized = true;
                } catch (SQLException e) {
                    connection.close();
                    throw e;
                }
            }
            return connection;
        }

        String url = setting("TAKEANOTE_DB_URL", "db.url");
        String user = setting("TAKEANOTE_DB_USER", "db.user");
        String password = setting("TAKEANOTE_DB_PASSWORD", "db.password");

        if (url == null || url.isBlank()
                || user == null || user.isBlank()
                || password == null || password.isBlank()) {
            throw new SQLException("Database is not configured. Set TAKEANOTE_DB_URL, TAKEANOTE_DB_USER, and TAKEANOTE_DB_PASSWORD.");
        }

        Properties props = new Properties();

        props.setProperty("user", user);
        props.setProperty("password", password);

        // Neon necesita SSL.
        props.setProperty("sslmode", "require");

        // Evita que JavaFX se quede esperando demasiado si Neon tarda.
        props.setProperty("connectTimeout", "5");
        props.setProperty("socketTimeout", "8");

        // Ayuda a mantener conexiones más estables.
        props.setProperty("tcpKeepAlive", "true");

        return DriverManager.getConnection(url, props);
    }
}