package com.campus.lostfound.repository.jdbc;

import com.campus.lostfound.config.AppConfig;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Standard JDBC Connection Manager.
 * Activated when DB_URL environment variable is configured and a JDBC driver (e.g. sqlite-jdbc or mysql-connector-j)
 * is present on the classpath.
 */
public class JdbcConnectionManager {

    private final String url;
    private final String user;
    private final String password;

    public JdbcConnectionManager(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    public Connection getConnection() throws SQLException {
        if (user != null && !user.isBlank()) {
            return DriverManager.getConnection(url, user, password == null ? "" : password);
        }
        return DriverManager.getConnection(url);
    }

    public void runSqlScript(Path scriptPath) throws SQLException, IOException {
        String sql = Files.readString(scriptPath, StandardCharsets.UTF_8);
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            for (String statement : sql.split(";")) {
                String trimmed = statement.trim();
                if (!trimmed.isEmpty() && !trimmed.startsWith("--")) {
                    stmt.execute(trimmed);
                }
            }
        }
    }

    public void initializeSchemaIfNeeded() {
        try {
            runSqlScript(AppConfig.SQL_DIR.resolve("schema.sql"));
        } catch (Exception e) {
            throw new IllegalStateException("Failed to apply JDBC schema.sql", e);
        }
    }
}
