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

    // Loads defaults from classpath/install dir/CWD, overlaid by untracked db.local.properties.
    public static Properties loadDefaultProperties() {
        Properties config = new Properties();
        readClasspathIfExists("database/db.properties", config);

        Path installDir = resolveInstallDir();
        if (installDir != null) {
            readIfExists(installDir.resolve(DEFAULT_CONFIG), config);
            readIfExists(installDir.resolve(DATABASE_LOCAL_CONFIG), config);
            readIfExists(installDir.resolve(ROOT_LOCAL_CONFIG), config);
        }

        readIfExists(DEFAULT_CONFIG, config);
        readIfExists(DATABASE_LOCAL_CONFIG, config);
        readIfExists(ROOT_LOCAL_CONFIG, config);
        if (config.isEmpty()) {
            throw new IllegalStateException(
                    "Database config not found. Ensure " + DEFAULT_CONFIG + " is present next to the application.");
        }
        return config;
    }

    private static Path resolveInstallDir() {
        String appPath = System.getProperty("jpackage.app-path");
        if (appPath != null && !appPath.isBlank()) {
            Path parent = Paths.get(appPath).toAbsolutePath().getParent();
            if (parent != null) {
                return parent;
            }
        }
        try {
            if (MariaDbConnectionFactory.class.getProtectionDomain() != null
                    && MariaDbConnectionFactory.class.getProtectionDomain().getCodeSource() != null) {
                Path codeLocation = Paths.get(
                        MariaDbConnectionFactory.class.getProtectionDomain().getCodeSource().getLocation().toURI());
                Path dir = Files.isRegularFile(codeLocation) ? codeLocation.getParent() : codeLocation;
                if (dir != null) {
                    if ("app".equalsIgnoreCase(String.valueOf(dir.getFileName())) && dir.getParent() != null) {
                        return dir.getParent();
                    }
                    return dir;
                }
            }
        } catch (Exception ignored) {
            // Fall back cleanly to classpath and working directory lookup.
        }
        return null;
    }

    private static void readClasspathIfExists(String resourcePath, Properties target) {
        try (InputStream in = MariaDbConnectionFactory.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (in == null) {
                return;
            }
            Properties loaded = new Properties();
            loaded.load(in);
            target.putAll(loaded);
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot read bundled database config: " + resourcePath, ex);
        }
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
