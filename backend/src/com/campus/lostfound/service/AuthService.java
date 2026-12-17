package com.campus.lostfound.service;

import com.campus.lostfound.config.AppConfig;
import com.campus.lostfound.model.Enums.UserRole;
import com.campus.lostfound.model.User;
import com.campus.lostfound.repository.UserRepository;
import com.campus.lostfound.util.SecurityUtil;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handles college user registration, authentication, and HMAC-signed session tokens
 * (stateless across container instances while supporting explicit logout revocation).
 */
public class AuthService {

    private static final long SESSION_TTL_SECONDS = 7L * 24 * 3600;

    private final UserRepository userRepo;
    private final Set<String> revokedTokens = ConcurrentHashMap.newKeySet();

    public AuthService(UserRepository userRepo) {
        this.userRepo = userRepo;
    }

    public Map<String, Object> register(String fullName, String collegeEmail, String password,
                                        String roleStr, String department, String campusIdNo, String phone) {
        if (fullName == null || fullName.trim().length() < 2) {
            throw new IllegalArgumentException("Full name must be at least 2 characters.");
        }
        String email = normalizeAndValidateCollegeEmail(collegeEmail);
        if (password == null || password.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters.");
        }
        if (userRepo.findByEmail(email).isPresent()) {
            throw new IllegalArgumentException("An account with this college email already exists.");
        }

        UserRole role = UserRole.fromString(roleStr);
        if (role == UserRole.ADMIN) {
            role = UserRole.STUDENT; // Self-registration cannot escalate to ADMIN
        }

        String salt = SecurityUtil.newSalt();
        String hash = SecurityUtil.hashPassword(password, salt);
        User user = new User(
            SecurityUtil.newId("usr"),
            fullName.trim(),
            email,
            hash,
            salt,
            role,
            safeTrim(department, "General"),
            safeTrim(campusIdNo, ""),
            safeTrim(phone, ""),
            SecurityUtil.nowTimestamp()
        );
        userRepo.save(user);

        String token = createSignedToken(user.getId());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", token);
        result.put("user", toPublicUserMap(user));
        return result;
    }

    public Map<String, Object> login(String collegeEmail, String password) {
        if (collegeEmail == null || collegeEmail.isBlank() || password == null || password.isBlank()) {
            throw new IllegalArgumentException("College email and password are required.");
        }
        String email = collegeEmail.trim().toLowerCase();
        User user = userRepo.findByEmail(email)
            .orElseThrow(() -> new IllegalArgumentException("Invalid college email or password."));

        if (!SecurityUtil.verifyPassword(password, user.getPasswordSalt(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid college email or password.");
        }

        String token = createSignedToken(user.getId());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", token);
        result.put("user", toPublicUserMap(user));
        return result;
    }

    public void logout(String token) {
        if (token != null && !token.isBlank()) {
            revokedTokens.add(token);
        }
    }

    public Optional<User> authenticate(String token) {
        if (token == null || token.isBlank() || revokedTokens.contains(token)) return Optional.empty();
        String userId = verifySignedToken(token);
        if (userId == null) return Optional.empty();
        return userRepo.findById(userId);
    }

    private String createSignedToken(String userId) {
        long exp = Instant.now().getEpochSecond() + SESSION_TTL_SECONDS;
        String payload = Base64.getUrlEncoder().withoutPadding()
            .encodeToString((userId + "|" + exp).getBytes(StandardCharsets.UTF_8));
        String sig = hmacSign(payload);
        return payload + "." + sig;
    }

    private String verifySignedToken(String token) {
        int dot = token.indexOf('.');
        if (dot <= 0) return null;
        String payload = token.substring(0, dot);
        String sig = token.substring(dot + 1);
        String expected = hmacSign(payload);
        if (!MessageDigest.isEqual(sig.getBytes(StandardCharsets.UTF_8), expected.getBytes(StandardCharsets.UTF_8))) {
            return null;
        }
        try {
            String decoded = new String(Base64.getUrlDecoder().decode(payload), StandardCharsets.UTF_8);
            String[] parts = decoded.split("\\|", 2);
            if (parts.length != 2) return null;
            long exp = Long.parseLong(parts[1]);
            if (Instant.now().getEpochSecond() > exp) return null;
            return parts[0];
        } catch (Exception e) {
            return null;
        }
    }

    private String hmacSign(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(AppConfig.SESSION_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        } catch (Exception e) {
            throw new IllegalStateException("HMAC-SHA256 unavailable", e);
        }
    }

    public Optional<User> findById(String id) {
        return userRepo.findById(id);
    }

    public Map<String, Object> toPublicUserMap(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("fullName", u.getFullName());
        m.put("collegeEmail", u.getCollegeEmail());
        m.put("role", u.getRole().name());
        m.put("department", u.getDepartment());
        m.put("campusIdNo", u.getCampusIdNo());
        m.put("phone", u.getPhone());
        m.put("createdAt", u.getCreatedAt());
        return m;
    }

    public static String normalizeAndValidateCollegeEmail(String rawEmail) {
        if (rawEmail == null || rawEmail.isBlank()) {
            throw new IllegalArgumentException("College email is required.");
        }
        String email = rawEmail.trim().toLowerCase();
        if (!email.contains("@") || email.startsWith("@") || email.endsWith("@")) {
            throw new IllegalArgumentException("Please enter a valid college email address.");
        }
        boolean validDomain = AppConfig.ALLOWED_EMAIL_DOMAINS.stream().anyMatch(email::endsWith);
        if (!validDomain) {
            throw new IllegalArgumentException("Use an official college email (e.g., name@lnct.ac.in or .ac.in / .edu).");
        }
        return email;
    }

    private String safeTrim(String val, String fallback) {
        return (val == null || val.isBlank()) ? fallback : val.trim();
    }
}
