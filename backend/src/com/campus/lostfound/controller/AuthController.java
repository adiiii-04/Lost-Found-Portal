package com.campus.lostfound.controller;

import com.campus.lostfound.model.User;
import com.campus.lostfound.service.AuthService;
import com.campus.lostfound.util.HttpUtil;
import com.campus.lostfound.util.JsonUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Handles /api/auth/* endpoints for registration, login, logout, and session lookup.
 */
public class AuthController implements HttpHandler {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (HttpUtil.handlePreflight(exchange)) return;
        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod().toUpperCase();

        try {
            if (path.endsWith("/register") && "POST".equals(method)) {
                handleRegister(exchange);
            } else if (path.endsWith("/login") && "POST".equals(method)) {
                handleLogin(exchange);
            } else if (path.endsWith("/logout") && "POST".equals(method)) {
                handleLogout(exchange);
            } else if (path.endsWith("/me") && "GET".equals(method)) {
                handleMe(exchange);
            } else {
                HttpUtil.sendError(exchange, 404, "Auth endpoint not found.");
            }
        } catch (IllegalArgumentException e) {
            HttpUtil.sendError(exchange, 400, e.getMessage());
        } catch (Exception e) {
            HttpUtil.sendError(exchange, 500, "Authentication error: " + e.getMessage());
        }
    }

    private void handleRegister(HttpExchange exchange) throws IOException {
        Map<String, Object> body = JsonUtil.parseObject(HttpUtil.readBody(exchange));
        Map<String, Object> res = authService.register(
            JsonUtil.getString(body, "fullName"),
            JsonUtil.getString(body, "collegeEmail"),
            JsonUtil.getString(body, "password"),
            JsonUtil.getString(body, "role"),
            JsonUtil.getString(body, "department"),
            JsonUtil.getString(body, "campusIdNo"),
            JsonUtil.getString(body, "phone")
        );
        setSessionCookie(exchange, String.valueOf(res.get("token")));
        HttpUtil.sendSuccess(exchange, 201, res);
    }

    private void handleLogin(HttpExchange exchange) throws IOException {
        Map<String, Object> body = JsonUtil.parseObject(HttpUtil.readBody(exchange));
        Map<String, Object> res = authService.login(
            JsonUtil.getString(body, "collegeEmail"),
            JsonUtil.getString(body, "password")
        );
        setSessionCookie(exchange, String.valueOf(res.get("token")));
        HttpUtil.sendSuccess(exchange, 200, res);
    }

    private void handleLogout(HttpExchange exchange) throws IOException {
        String token = HttpUtil.extractBearerOrCookieToken(exchange);
        authService.logout(token);
        exchange.getResponseHeaders().add("Set-Cookie", "lf_session=; Path=/; Max-Age=0; HttpOnly; SameSite=Lax");
        HttpUtil.sendSuccess(exchange, 200, Map.of("message", "Logged out successfully."));
    }

    private void handleMe(HttpExchange exchange) throws IOException {
        String token = HttpUtil.extractBearerOrCookieToken(exchange);
        Optional<User> user = authService.authenticate(token);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("authenticated", user.isPresent());
        res.put("user", user.map(authService::toPublicUserMap).orElse(null));
        HttpUtil.sendSuccess(exchange, 200, res);
    }

    private void setSessionCookie(HttpExchange exchange, String token) {
        exchange.getResponseHeaders().add("Set-Cookie", "lf_session=" + token + "; Path=/; HttpOnly; SameSite=Lax");
    }
}
