package com.campus.lostfound;

import com.campus.lostfound.config.AppConfig;
import com.campus.lostfound.controller.*;
import com.campus.lostfound.repository.*;
import com.campus.lostfound.repository.file.*;
import com.campus.lostfound.repository.jdbc.JdbcConnectionManager;
import com.campus.lostfound.repository.jdbc.JdbcRepositories.*;
import com.campus.lostfound.service.*;
import com.campus.lostfound.util.HttpUtil;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * Main entry point for the Campus Lost & Found Portal Java Backend Server.
 * Wires Repository -> Service -> Controller layers and starts the embedded JDK HTTP server.
 */
public class Main {

    public static void main(String[] args) throws IOException {
        UserRepository userRepo;
        ItemRepository itemRepo;
        ImageRepository imageRepo;
        ClaimRepository claimRepo;
        StatusHistoryRepository historyRepo;
        String storageMode;

        if (AppConfig.useJdbc()) {
            JdbcConnectionManager cm = new JdbcConnectionManager(AppConfig.DB_URL, AppConfig.DB_USER, AppConfig.DB_PASS);
            cm.initializeSchemaIfNeeded();
            userRepo = new JdbcUserRepository(cm);
            itemRepo = new JdbcItemRepository(cm);
            imageRepo = new JdbcImageRepository(cm);
            claimRepo = new JdbcClaimRepository(cm);
            historyRepo = new JdbcStatusHistoryRepository(cm);
            storageMode = "JDBC (" + AppConfig.DB_URL + ")";
        } else {
            FileDataStore store = new FileDataStore();
            userRepo = new FileUserRepository(store);
            itemRepo = new FileItemRepository(store);
            imageRepo = new FileImageRepository(store);
            claimRepo = new FileClaimRepository(store);
            historyRepo = new FileStatusHistoryRepository(store);
            storageMode = "Local Relational JSON Store (" + AppConfig.DATA_DIR + ")";
        }

        // Service Layer
        AuthService authService = new AuthService(userRepo);
        ImageService imageService = new ImageService(imageRepo);
        MatchService matchService = new MatchService(itemRepo);
        ItemService itemService = new ItemService(
            itemRepo, userRepo, imageRepo, claimRepo, historyRepo, imageService, matchService
        );
        ClaimService claimService = new ClaimService(claimRepo, itemRepo, userRepo, historyRepo);
        AdminService adminService = new AdminService(
            itemRepo, claimRepo, userRepo, imageRepo, historyRepo, itemService, claimService
        );

        // Controller Layer
        AuthController authController = new AuthController(authService);
        ItemController itemController = new ItemController(itemService, claimService, adminService, authService);
        ClaimController claimController = new ClaimController(claimService, authService);
        AdminController adminController = new AdminController(adminService, authService);
        UploadController uploadController = new UploadController(imageService, authService);
        StaticController staticController = new StaticController();

        HttpServer server = HttpServer.create(new InetSocketAddress(AppConfig.PORT), 0);
        server.createContext("/api/health", exchange -> {
            if (HttpUtil.handlePreflight(exchange)) return;
            Map<String, Object> health = new LinkedHashMap<>();
            health.put("status", "UP");
            health.put("campus", AppConfig.CAMPUS_NAME);
            health.put("storage", storageMode);
            health.put("metrics", adminService.getPublicMetrics());
            HttpUtil.sendSuccess(exchange, 200, health);
        });
        server.createContext("/api/auth", authController);
        server.createContext("/api/items", itemController);
        server.createContext("/api/claims", claimController);
        server.createContext("/api/admin", adminController);
        server.createContext("/api/uploads", uploadController);
        server.createContext("/uploads", uploadController);
        server.createContext("/", staticController);

        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();

        System.out.println("==========================================================");
        System.out.println("  " + AppConfig.PORTAL_TITLE + " (" + AppConfig.CAMPUS_NAME + ")");
        System.out.println("  Server running at : http://localhost:" + AppConfig.PORT);
        System.out.println("  Data storage mode : " + storageMode);
        System.out.println("==========================================================");
    }
}
