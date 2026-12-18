package db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.*;
import java.util.Properties;

/** Provides MySQL connections and initializes the application schema. */
public class DBConnection {
    private static final String DEFAULT_HOST = "localhost";
    private static final String DEFAULT_PORT = "3306";
    private static final String DEFAULT_DATABASE = "cyber_engine";

    public static Connection getConnection() throws SQLException {
        Properties config = loadConfig();
        String database = config.getProperty("db.name", DEFAULT_DATABASE);
        if (!database.matches("[A-Za-z0-9_]+")) {
            throw new SQLException("Database name may contain only letters, numbers, and underscores.");
        }
        String url = buildUrl(config, database);
        return DriverManager.getConnection(url, connectionProperties(config));
    }

    public static void initDatabase() throws SQLException {
        Properties config = loadConfig();
        String database = config.getProperty("db.name", DEFAULT_DATABASE);
        if (!database.matches("[A-Za-z0-9_]+")) {
            throw new SQLException("Database name may contain only letters, numbers, and underscores.");
        }
        try (Connection c = DriverManager.getConnection(buildUrl(config, null), connectionProperties(config));
             Statement s = c.createStatement()) {
            s.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + database.replace("`", "``") + "`");
        }
        try (Connection c = DriverManager.getConnection(buildUrl(config, database), connectionProperties(config));
             Statement s = c.createStatement()) {
            s.executeUpdate("CREATE TABLE IF NOT EXISTS users ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY,"
                    + "username VARCHAR(100) UNIQUE NOT NULL,"
                    + "password VARCHAR(255) NULL,"
                    + "password_hash VARCHAR(255) NULL,"
                    + "password_salt VARCHAR(255) NULL,"
                    + "force_password_change BOOLEAN NOT NULL DEFAULT FALSE,"
                    + "role VARCHAR(20) NOT NULL)");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS alerts ("
                    + "id INT PRIMARY KEY, description VARCHAR(500), severity VARCHAR(20),"
                    + "source_ip VARCHAR(100), status VARCHAR(30) NOT NULL DEFAULT 'OPEN')");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS investigations ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, alert_id INT, note TEXT, status VARCHAR(30),"
                    + "created_at DATETIME NULL, analyst VARCHAR(100),"
                    + "FOREIGN KEY (alert_id) REFERENCES alerts(id) ON DELETE CASCADE)");

            ensureColumn(c, "users", "password", "VARCHAR(255) NULL");
            ensureColumn(c, "users", "password_hash", "VARCHAR(255) NULL");
            ensureColumn(c, "users", "password_salt", "VARCHAR(255) NULL");
            ensureColumn(c, "users", "force_password_change",
                    "BOOLEAN NOT NULL DEFAULT FALSE");
            ensureColumn(c, "investigations", "analyst", "VARCHAR(100) NULL");
            migrateInvestigationTimestamp(c);
        }
    }

    private static Properties loadConfig() throws SQLException {
        Properties config = new Properties();
        Path configPath = Paths.get("db.properties");
        if (Files.exists(configPath)) {
            try (InputStream input = Files.newInputStream(configPath)) {
                config.load(input);
            } catch (IOException ex) {
                throw new SQLException("Could not read db.properties.", ex);
            }
        }
        setDefault(config, "db.host", System.getenv("CYBER_DB_HOST"), DEFAULT_HOST);
        setDefault(config, "db.port", System.getenv("CYBER_DB_PORT"), DEFAULT_PORT);
        setDefault(config, "db.name", System.getenv("CYBER_DB_NAME"), DEFAULT_DATABASE);
        setDefault(config, "db.user", System.getenv("CYBER_DB_USER"), null);
        setDefault(config, "db.password", System.getenv("CYBER_DB_PASSWORD"), null);
        if (config.getProperty("db.user") == null || config.getProperty("db.password") == null) {
            throw new SQLException("Database credentials are missing. Configure db.properties or CYBER_DB_USER/"
                    + "CYBER_DB_PASSWORD.");
        }
        return config;
    }

    private static void setDefault(Properties config, String key, String environmentValue, String fallback) {
        if (config.getProperty(key) == null && (environmentValue != null || fallback != null)) {
            config.setProperty(key, environmentValue == null ? fallback : environmentValue);
        }
    }

    private static Properties connectionProperties(Properties config) {
        Properties properties = new Properties();
        properties.setProperty("user", config.getProperty("db.user"));
        properties.setProperty("password", config.getProperty("db.password"));
        return properties;
    }

    private static String buildUrl(Properties config, String database) {
        StringBuilder url = new StringBuilder("jdbc:mysql://")
                .append(config.getProperty("db.host")).append(':')
                .append(config.getProperty("db.port")).append('/');
        if (database != null) url.append(database);
        return url.append("?useSSL=false&serverTimezone=UTC").toString();
    }

    private static void ensureColumn(Connection connection, String table, String column, String definition)
            throws SQLException {
        DatabaseMetaData metadata = connection.getMetaData();
        try (ResultSet columns = metadata.getColumns(connection.getCatalog(), null, table, null)) {
            while (columns.next()) {
                if (column.equalsIgnoreCase(columns.getString("COLUMN_NAME"))) return;
            }
        }
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("ALTER TABLE `" + table + "` ADD COLUMN `" + column + "` " + definition);
        }
    }

    private static void migrateInvestigationTimestamp(Connection connection) throws SQLException {
        int dataType = 0;
        try (ResultSet columns = connection.getMetaData()
                .getColumns(connection.getCatalog(), null, "investigations", "created_at")) {
            if (columns.next()) dataType = columns.getInt("DATA_TYPE");
        }
        if (dataType != Types.VARCHAR && dataType != Types.CHAR && dataType != Types.LONGVARCHAR) return;

        try (Statement statement = connection.createStatement();
             ResultSet invalid = statement.executeQuery("SELECT COUNT(*) FROM investigations "
                     + "WHERE created_at IS NOT NULL AND TRIM(created_at) <> '' "
                     + "AND STR_TO_DATE(created_at, '%Y-%m-%d %H:%i:%s') IS NULL")) {
            invalid.next();
            if (invalid.getInt(1) > 0) {
                throw new SQLException("Some investigation timestamps are not in yyyy-MM-dd HH:mm:ss format. "
                        + "Back up and correct those rows before restarting.");
            }
        }
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("UPDATE investigations SET created_at=NULL "
                    + "WHERE created_at IS NOT NULL AND TRIM(created_at)=''");
            statement.executeUpdate("ALTER TABLE investigations MODIFY COLUMN created_at DATETIME NULL");
        }
    }
}
