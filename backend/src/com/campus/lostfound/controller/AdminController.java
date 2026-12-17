package com.campus.lostfound.controller;

import com.campus.lostfound.model.User;
import com.campus.lostfound.service.AdminService;
import com.campus.lostfound.service.AuthService;
import com.campus.lostfound.util.HttpUtil;
import com.campus.lostfound.util.JsonUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * Handles /api/admin/* endpoints for campus metrics, status updates, and spam/invalid item removal.
 */
public class AdminController implements HttpHandler {

    private final AdminService adminService;
    private final AuthService authService;

    public AdminController(AdminService adminService, AuthService authService) {
        this.adminService = adminService;
        this.authService = authService;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (HttpUtil.handlePreflight(exchange)) return;

        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod().toUpperCase();
        User currentUser = authService.authenticate(HttpUtil.extractBearerOrCookieToken(exchange)).orElse(null);

        if (currentUser == null) {
            HttpUtil.sendError(exchange, 401, "Please log in to access dashboard actions.");
            return;
        }

        try {
            if ("/api/admin/dashboard".equals(path) && "GET".equals(method)) {
                HttpUtil.sendSuccess(exchange, 200, adminService.getDashboardData(currentUser));
                return;
            }

            if (path.startsWith("/api/admin/items/") && path.endsWith("/status") && ("PATCH".equals(method) || "POST".equals(method))) {
                String itemId = path.substring("/api/admin/items/".length(), path.length() - "/status".length());
                Map<String, Object> body = JsonUtil.parseObject(HttpUtil.readBody(exchange));
                Map<String, Object> updated = adminService.updateItemStatus(
                    currentUser,
                    itemId,
                    JsonUtil.getString(body, "status"),
                    JsonUtil.getString(body, "note")
                );
                HttpUtil.sendSuccess(exchange, 200, Map.of("item", updated));
                return;
            }

            if (path.startsWith("/api/admin/items/") && "DELETE".equals(method)) {
                String itemId = path.substring("/api/admin/items/".length());
                adminService.deleteItem(currentUser, itemId);
                HttpUtil.sendSuccess(exchange, 200, Map.of("message", "Item listing removed."));
                return;
            }

            HttpUtil.sendError(exchange, 404, "Admin endpoint not found.");
        } catch (IllegalArgumentException e) {
            HttpUtil.sendError(exchange, 400, e.getMessage());
        } catch (NoSuchElementException e) {
            HttpUtil.sendError(exchange, 404, e.getMessage());
        } catch (SecurityException e) {
            HttpUtil.sendError(exchange, 403, e.getMessage());
        } catch (Exception e) {
            HttpUtil.sendError(exchange, 500, "Admin error: " + e.getMessage());
        }
    }
}
