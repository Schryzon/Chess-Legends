package chesslegends.infrastructure.dao;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class MariaDbConnectionFactory {

    public static final Path DEFAULT_CONFIG = Paths.get("database", "db.properties");
    public static final Path ROOT_LOCAL_CONFIG = Paths.get("db.local.properties");
    public static final Path DATABASE_LOCAL_CONFIG = Paths.get("database", "db.local.properties");

    private static final String DEFAULT_DRIVER = "org.mariadb.jdbc.Driver";
    private static final String DEFAULT_TIMEOUT_MS = "3000";

    private final String driverClassName;
    private final String url;
    private final String user;
    private final String password;
    private final int connectTimeoutMs;

    public MariaDbConnectionFactory() {
        this(loadDefaultProperties());
    }

    public MariaDbConnectionFactory(Properties config) {
        this.url = requireProperty(config, "db.url");
        this.driverClassName = config.getProperty("db.driver", DEFAULT_DRIVER).trim();
        this.user = config.getProperty("db.user", "root").trim();
        this.password = config.getProperty("db.password", "");
        this.connectTimeoutMs = parseTimeout(config.getProperty("db.connectTimeoutMs", DEFAULT_TIMEOUT_MS));
    }

    public Connection openConnection() throws SQLException {
        loadDriver();
        Properties connectionProps = new Properties();
        connectionProps.setProperty("user", user);
        connectionProps.setProperty("password", password);
        // Fails fast when the server is down so the UI can fall back to Guest mode.
        connectionProps.setProperty("connectTimeout", String.valueOf(connectTimeoutMs));
        return DriverManager.getConnection(url, connectionProps);
    }

    public boolean isAvailable() {
        try (Connection conn = openConnection()) {
            return conn.isValid(2);
        } catch (SQLException ex) {
            return false;
        }
    }

    public String getUrl() {
        return url;
    }

    public String getUser() {
        return user;
    }

    public int getConnectTimeoutMs() {
        return connectTimeoutMs;
    }

    // db.local.properties (untracked) overrides the committed defaults key by key.
    public static Properties loadDefaultProperties() {
        Properties config = new Properties();
        readIfExists(DEFAULT_CONFIG, config);
        readIfExists(DATABASE_LOCAL_CONFIG, config);
        readIfExists(ROOT_LOCAL_CONFIG, config);
        if (config.isEmpty()) {
            throw new IllegalStateException(
                    "Database config not found. Run the app from the project root so "
                            + DEFAULT_CONFIG + " can be read.");
        }
        return config;
    }

    private static void readIfExists(Path path, Properties target) {
        if (!Files.isRegularFile(path)) {
            return;
        }
        try (InputStream in = Files.newInputStream(path)) {
            Properties loaded = new Properties();
            loaded.load(in);
            target.putAll(loaded);
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot read database config: " + path, ex);
        }
    }

    private void loadDriver() throws SQLException {
        try {
            Class.forName(driverClassName);
        } catch (ClassNotFoundException ex) {
            throw new SQLException(
                    "JDBC driver " + driverClassName + " not found. Add lib/*.jar to the classpath.", ex);
        }
    }

    private static String requireProperty(Properties config, String key) {
        String value = config.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing required database property: " + key);
        }
        return value.trim();
    }

    private static int parseTimeout(String raw) {
        try {
            int value = Integer.parseInt(raw.trim());
            return value > 0 ? value : Integer.parseInt(DEFAULT_TIMEOUT_MS);
        } catch (NumberFormatException ex) {
            return Integer.parseInt(DEFAULT_TIMEOUT_MS);
        }
    }
}
