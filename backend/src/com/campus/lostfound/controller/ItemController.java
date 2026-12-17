package com.campus.lostfound.controller;

import com.campus.lostfound.model.User;
import com.campus.lostfound.service.*;
import com.campus.lostfound.util.HttpUtil;
import com.campus.lostfound.util.JsonUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.util.*;

/**
 * Handles /api/items, /api/items/{id}, /api/items/{id}/matches, and /api/items/{id}/claims.
 */
public class ItemController implements HttpHandler {

    private final ItemService itemService;
    private final ClaimService claimService;
    private final AdminService adminService;
    private final AuthService authService;

    public ItemController(ItemService itemService, ClaimService claimService,
                          AdminService adminService, AuthService authService) {
        this.itemService = itemService;
        this.claimService = claimService;
        this.adminService = adminService;
        this.authService = authService;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (HttpUtil.handlePreflight(exchange)) return;

        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod().toUpperCase();
        String token = HttpUtil.extractBearerOrCookieToken(exchange);
        User currentUser = authService.authenticate(token).orElse(null);

        try {
            if ("/api/items".equals(path) || "/api/items/".equals(path)) {
                if ("GET".equals(method)) {
                    handleList(exchange);
                } else if ("POST".equals(method)) {
                    if (currentUser == null) {
                        HttpUtil.sendError(exchange, 401, "Please log in with your college email to report an item.");
                        return;
                    }
                    handleCreate(exchange, currentUser);
                } else {
                    HttpUtil.sendError(exchange, 405, "Method not allowed.");
                }
                return;
            }

            // Sub-routes under /api/items/{id}...
            String remainder = path.substring("/api/items/".length());
            if (remainder.endsWith("/claims") && "POST".equals(method)) {
                if (currentUser == null) {
                    HttpUtil.sendError(exchange, 401, "Please log in to submit a claim request.");
                    return;
                }
                String itemId = remainder.substring(0, remainder.length() - "/claims".length());
                handleSubmitClaim(exchange, currentUser, itemId);
            } else if (remainder.endsWith("/matches") && "GET".equals(method)) {
                String itemId = remainder.substring(0, remainder.length() - "/matches".length());
                HttpUtil.sendSuccess(exchange, 200, Map.of("matches", itemService.getMatchesForItem(itemId)));
            } else if (!remainder.contains("/") && "GET".equals(method)) {
                Optional<Map<String, Object>> detail = itemService.getItemDetail(remainder, currentUser);
                if (detail.isEmpty()) {
                    HttpUtil.sendError(exchange, 404, "Item not found.");
                } else {
                    HttpUtil.sendSuccess(exchange, 200, Map.of("item", detail.get()));
                }
            } else if (!remainder.contains("/") && "DELETE".equals(method)) {
                if (currentUser == null) {
                    HttpUtil.sendError(exchange, 401, "Authentication required.");
                    return;
                }
                adminService.deleteItem(currentUser, remainder);
                HttpUtil.sendSuccess(exchange, 200, Map.of("message", "Item removed."));
            } else {
                HttpUtil.sendError(exchange, 404, "Item endpoint not found.");
            }
        } catch (IllegalArgumentException e) {
            HttpUtil.sendError(exchange, 400, e.getMessage());
        } catch (NoSuchElementException e) {
            HttpUtil.sendError(exchange, 404, e.getMessage());
        } catch (SecurityException e) {
            HttpUtil.sendError(exchange, 403, e.getMessage());
        } catch (Exception e) {
            HttpUtil.sendError(exchange, 500, "Server error: " + e.getMessage());
        }
    }

    private void handleList(HttpExchange exchange) throws IOException {
        Map<String, String> q = HttpUtil.parseQuery(exchange.getRequestURI().getRawQuery());
        List<Map<String, Object>> items = itemService.searchItems(
            q.get("q"),
            q.get("type"),
            q.get("category"),
            q.get("status"),
            q.get("location"),
            q.get("sort")
        );
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("items", items);
        payload.put("metrics", adminService.getPublicMetrics());
        HttpUtil.sendSuccess(exchange, 200, payload);
    }

    private void handleCreate(HttpExchange exchange, User reporter) throws IOException {
        Map<String, Object> body = JsonUtil.parseObject(HttpUtil.readBody(exchange));
        Map<String, Object> created = itemService.createItem(
            reporter,
            JsonUtil.getString(body, "reportType"),
            JsonUtil.getString(body, "title"),
            JsonUtil.getString(body, "category"),
            JsonUtil.getString(body, "location"),
            JsonUtil.getString(body, "eventDate"),
            JsonUtil.getString(body, "description"),
            JsonUtil.getString(body, "distinguishingMarks"),
            JsonUtil.getString(body, "imageId"),
            JsonUtil.getString(body, "qrTagCode")
        );
        HttpUtil.sendSuccess(exchange, 201, created);
    }

    private void handleSubmitClaim(HttpExchange exchange, User claimant, String itemId) throws IOException {
        Map<String, Object> body = JsonUtil.parseObject(HttpUtil.readBody(exchange));
        Map<String, Object> claim = claimService.submitClaim(
            claimant,
            itemId,
            JsonUtil.getString(body, "proofDetails"),
            JsonUtil.getString(body, "contactNote")
        );
        HttpUtil.sendSuccess(exchange, 201, Map.of("claim", claim));
    }
}
