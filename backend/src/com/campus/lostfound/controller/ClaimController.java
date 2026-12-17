package com.campus.lostfound.controller;

import com.campus.lostfound.model.User;
import com.campus.lostfound.service.AuthService;
import com.campus.lostfound.service.ClaimService;
import com.campus.lostfound.util.HttpUtil;
import com.campus.lostfound.util.JsonUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * Handles /api/claims/* endpoints for viewing personal claims and verifying/updating claims.
 */
public class ClaimController implements HttpHandler {

    private final ClaimService claimService;
    private final AuthService authService;

    public ClaimController(ClaimService claimService, AuthService authService) {
        this.claimService = claimService;
        this.authService = authService;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (HttpUtil.handlePreflight(exchange)) return;

        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod().toUpperCase();
        User currentUser = authService.authenticate(HttpUtil.extractBearerOrCookieToken(exchange)).orElse(null);

        if (currentUser == null) {
            HttpUtil.sendError(exchange, 401, "Please log in to access claim actions.");
            return;
        }

        try {
            if ("/api/claims/my".equals(path) && "GET".equals(method)) {
                HttpUtil.sendSuccess(exchange, 200, Map.of("claims", claimService.getClaimsForUser(currentUser.getId())));
                return;
            }

            if (path.startsWith("/api/claims/") && path.endsWith("/verify") && ("POST".equals(method) || "PATCH".equals(method))) {
                String claimId = path.substring("/api/claims/".length(), path.length() - "/verify".length());
                Map<String, Object> body = JsonUtil.parseObject(HttpUtil.readBody(exchange));
                Map<String, Object> updated = claimService.updateClaimStatus(
                    currentUser,
                    claimId,
                    JsonUtil.getString(body, "claimStatus"),
                    JsonUtil.getString(body, "handoverNotes")
                );
                HttpUtil.sendSuccess(exchange, 200, Map.of("claim", updated));
                return;
            }

            HttpUtil.sendError(exchange, 404, "Claim endpoint not found.");
        } catch (IllegalArgumentException e) {
            HttpUtil.sendError(exchange, 400, e.getMessage());
        } catch (NoSuchElementException e) {
            HttpUtil.sendError(exchange, 404, e.getMessage());
        } catch (SecurityException e) {
            HttpUtil.sendError(exchange, 403, e.getMessage());
        } catch (Exception e) {
            HttpUtil.sendError(exchange, 500, "Claim processing error: " + e.getMessage());
        }
    }
}
