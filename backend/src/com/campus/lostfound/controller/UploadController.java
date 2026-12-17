package com.campus.lostfound.controller;

import com.campus.lostfound.model.ItemImage;
import com.campus.lostfound.model.User;
import com.campus.lostfound.service.AuthService;
import com.campus.lostfound.service.ImageService;
import com.campus.lostfound.util.HttpUtil;
import com.campus.lostfound.util.JsonUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import com.campus.lostfound.config.AppConfig;

/**
 * Handles image upload (POST /api/uploads) and serving uploaded files (GET /uploads/*).
 */
public class UploadController implements HttpHandler {

    private final ImageService imageService;
    private final AuthService authService;

    public UploadController(ImageService imageService, AuthService authService) {
        this.imageService = imageService;
        this.authService = authService;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (HttpUtil.handlePreflight(exchange)) return;
        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod().toUpperCase();

        if (path.startsWith("/api/uploads")) {
            if (!"POST".equals(method)) {
                HttpUtil.sendError(exchange, 405, "Method not allowed.");
                return;
            }
            User user = authService.authenticate(HttpUtil.extractBearerOrCookieToken(exchange)).orElse(null);
            if (user == null) {
                HttpUtil.sendError(exchange, 401, "Please log in to upload an item photo.");
                return;
            }
            try {
                Map<String, Object> body = JsonUtil.parseObject(HttpUtil.readBody(exchange));
                ItemImage saved = imageService.uploadBase64Image(
                    JsonUtil.getString(body, "imageData"),
                    JsonUtil.getString(body, "fileName"),
                    JsonUtil.getString(body, "mimeType"),
                    user.getId()
                );
                Map<String, Object> imgMap = new LinkedHashMap<>();
                imgMap.put("id", saved.getId());
                imgMap.put("fileName", saved.getFileName());
                imgMap.put("filePath", saved.getFilePath());
                imgMap.put("mimeType", saved.getMimeType());
                imgMap.put("fileSize", saved.getFileSize());
                HttpUtil.sendSuccess(exchange, 201, Map.of("image", imgMap));
            } catch (IllegalArgumentException e) {
                HttpUtil.sendError(exchange, 400, e.getMessage());
            } catch (Exception e) {
                HttpUtil.sendError(exchange, 500, "Upload failed: " + e.getMessage());
            }
            return;
        }

        // Serve uploaded image bytes under /uploads/{fileName}
        if (path.startsWith("/uploads/") && "GET".equals(method)) {
            String fileName = path.substring("/uploads/".length());
            if (fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
                HttpUtil.sendError(exchange, 400, "Invalid file path.");
                return;
            }
            Path file = AppConfig.UPLOADS_DIR.resolve(fileName).normalize();
            if (!file.startsWith(AppConfig.UPLOADS_DIR) || !Files.exists(file)) {
                HttpUtil.sendError(exchange, 404, "Uploaded image not found.");
                return;
            }
            String mime = detectMime(fileName);
            HttpUtil.sendBytes(exchange, 200, mime, Files.readAllBytes(file));
            return;
        }

        HttpUtil.sendError(exchange, 404, "Not found.");
    }

    private String detectMime(String name) {
        String lower = name.toLowerCase();
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".webp")) return "image/webp";
        if (lower.endsWith(".gif")) return "image/gif";
        if (lower.endsWith(".svg")) return "image/svg+xml";
        return "image/png";
    }
}
