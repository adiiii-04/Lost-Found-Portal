package com.campus.lostfound.controller;

import com.campus.lostfound.config.AppConfig;
import com.campus.lostfound.util.HttpUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Serves the HTML5, CSS3, Vanilla JS frontend and static seed item assets from frontend/.
 */
public class StaticController implements HttpHandler {

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            HttpUtil.sendError(exchange, 405, "Method not allowed.");
            return;
        }

        String rawPath = exchange.getRequestURI().getPath();
        if (rawPath == null || "/".equals(rawPath)) {
            rawPath = "/index.html";
        }

        String relative = rawPath.startsWith("/") ? rawPath.substring(1) : rawPath;
        Path resolved = AppConfig.FRONTEND_DIR.resolve(relative).normalize();
        if (!resolved.startsWith(AppConfig.FRONTEND_DIR)) {
            HttpUtil.sendError(exchange, 403, "Access denied.");
            return;
        }

        // SPA fallback to index.html for unknown non-file routes
        if (!Files.exists(resolved) || Files.isDirectory(resolved)) {
            if (!relative.contains(".")) {
                resolved = AppConfig.FRONTEND_DIR.resolve("index.html");
            } else {
                HttpUtil.sendError(exchange, 404, "Static resource not found.");
                return;
            }
        }

        byte[] content = Files.readAllBytes(resolved);
        HttpUtil.sendBytes(exchange, 200, mimeType(resolved.getFileName().toString()), content);
    }

    private String mimeType(String fileName) {
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".html")) return "text/html; charset=UTF-8";
        if (lower.endsWith(".css")) return "text/css; charset=UTF-8";
        if (lower.endsWith(".js")) return "application/javascript; charset=UTF-8";
        if (lower.endsWith(".svg")) return "image/svg+xml";
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".json")) return "application/json; charset=UTF-8";
        return "application/octet-stream";
    }
}
