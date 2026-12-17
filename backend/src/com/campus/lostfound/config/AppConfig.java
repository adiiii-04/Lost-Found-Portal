package com.campus.lostfound.config;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/**
 * Central application configuration for the Campus Lost & Found Portal.
 * Supports environment variable overrides for port, storage paths, and optional JDBC DB.
 */
public final class AppConfig {

    public static final String CAMPUS_NAME = "LNCT, Bhopal";
    public static final String PORTAL_TITLE = "LNCT Lost & Found Portal";
    public static final List<String> ALLOWED_EMAIL_DOMAINS = List.of(
        "@lnct.ac.in", "@lnctu.ac.in", ".ac.in", ".edu", ".edu.in"
    );

    public static final int PORT = parsePort(System.getenv("PORT"), 8080);
    public static final Path BASE_DIR = Paths.get("").toAbsolutePath().normalize();
    public static final Path FRONTEND_DIR = BASE_DIR.resolve("frontend");
    public static final Path UPLOADS_DIR = resolveDir("UPLOADS_DIR", "uploads");
    public static final Path DATA_DIR = resolveDir("DATA_DIR", "data");
    public static final Path SQL_DIR = BASE_DIR.resolve("sql");

    public static final String SESSION_SECRET = resolveEnv("SESSION_SECRET", "lnct-lost-found-campus-secret-2026");

    // Optional JDBC configuration (if a SQLite/MySQL driver jar is placed in lib/ and DB_URL is set)
    public static final String DB_URL = System.getenv("DB_URL");
    public static final String DB_USER = System.getenv("DB_USER");
    public static final String DB_PASS = System.getenv("DB_PASS");

    public static final long MAX_UPLOAD_BYTES = 5L * 1024 * 1024; // 5 MB

    private AppConfig() {}

    private static Path resolveDir(String envKey, String defaultSubdir) {
        String override = System.getenv(envKey);
        if (override != null && !override.isBlank()) {
            return Paths.get(override.trim()).toAbsolutePath().normalize();
        }
        return BASE_DIR.resolve(defaultSubdir);
    }

    private static String resolveEnv(String key, String fallback) {
        String v = System.getenv(key);
        return (v != null && !v.isBlank()) ? v.trim() : fallback;
    }

    private static int parsePort(String raw, int fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        try {
            int parsed = Integer.parseInt(raw.trim());
            return (parsed > 0 && parsed <= 65535) ? parsed : fallback;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    public static boolean useJdbc() {
        return DB_URL != null && !DB_URL.isBlank();
    }
}
