package com.campus.lostfound.service;

import com.campus.lostfound.model.*;
import com.campus.lostfound.model.Enums.*;
import com.campus.lostfound.repository.*;
import com.campus.lostfound.util.SecurityUtil;

import java.util.*;

/**
 * Provides campus-wide dashboard metrics, item status moderation, and spam/invalid entry removal.
 */
public class AdminService {

    private final ItemRepository itemRepo;
    private final ClaimRepository claimRepo;
    private final UserRepository userRepo;
    private final ImageRepository imageRepo;
    private final StatusHistoryRepository historyRepo;
    private final ItemService itemService;
    private final ClaimService claimService;

    public AdminService(ItemRepository itemRepo, ClaimRepository claimRepo, UserRepository userRepo,
                        ImageRepository imageRepo, StatusHistoryRepository historyRepo,
                        ItemService itemService, ClaimService claimService) {
        this.itemRepo = itemRepo;
        this.claimRepo = claimRepo;
        this.userRepo = userRepo;
        this.imageRepo = imageRepo;
        this.historyRepo = historyRepo;
        this.itemService = itemService;
        this.claimService = claimService;
    }

    public Map<String, Object> getPublicMetrics() {
        List<Item> items = itemRepo.findAll();
        List<Claim> claims = claimRepo.findAll();

        long lostCount = items.stream().filter(i -> i.getReportType() == ReportType.LOST).count();
        long foundCount = items.stream().filter(i -> i.getReportType() == ReportType.FOUND).count();
        long openCount = items.stream().filter(i -> i.getStatus() == ItemStatus.OPEN).count();
        long claimPendingCount = items.stream().filter(i -> i.getStatus() == ItemStatus.CLAIM_PENDING).count();
        long recoveredCount = items.stream().filter(i -> i.getStatus() == ItemStatus.RECOVERED).count();
        long pendingClaimsCount = claims.stream().filter(c -> c.getClaimStatus() == ClaimStatus.PENDING).count();

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalItems", items.size());
        stats.put("lostReports", lostCount);
        stats.put("foundReports", foundCount);
        stats.put("openItems", openCount);
        stats.put("claimPendingItems", claimPendingCount);
        stats.put("recoveredItems", recoveredCount);
        stats.put("totalClaims", claims.size());
        stats.put("pendingClaims", pendingClaimsCount);
        stats.put("registeredUsers", userRepo.findAll().size());
        return stats;
    }

    public Map<String, Object> getDashboardData(User actor) {
        requireAdminOrStaff(actor);
        Map<String, Object> dashboard = new LinkedHashMap<>();
        dashboard.put("metrics", getPublicMetrics());
        dashboard.put("items", itemService.searchItems("", "ALL", "all", "ALL", "all", "newest"));
        dashboard.put("claims", claimService.getAllClaimsEnriched());
        return dashboard;
    }

    public Map<String, Object> updateItemStatus(User actor, String itemId, String statusStr, String note) {
        requireAdminOrStaffOrReporter(actor, itemId);
        Item item = itemRepo.findById(itemId)
            .orElseThrow(() -> new NoSuchElementException("Item not found."));

        ItemStatus newStatus = ItemStatus.fromString(statusStr);
        String prev = item.getStatus().name();
        String now = SecurityUtil.nowTimestamp();

        item.setStatus(newStatus);
        item.setUpdatedAt(now);
        itemRepo.save(item);

        historyRepo.save(new StatusHistory(
            SecurityUtil.newId("hst"),
            itemId,
            prev,
            newStatus.name(),
            actor.getId(),
            (note != null && !note.isBlank()) ? note.trim() : "Status updated to " + newStatus.displayLabel() + " by " + actor.getFullName(),
            now
        ));

        return itemService.toItemDetailMap(item, actor);
    }

    public void deleteItem(User actor, String itemId) {
        requireAdminOrStaffOrReporter(actor, itemId);
        if (itemRepo.findById(itemId).isEmpty()) {
            throw new NoSuchElementException("Item not found.");
        }
        claimRepo.deleteByItemId(itemId);
        imageRepo.deleteByItemId(itemId);
        historyRepo.deleteByItemId(itemId);
        itemRepo.deleteById(itemId);
    }

    private void requireAdminOrStaff(User actor) {
        if (actor == null || (actor.getRole() != UserRole.ADMIN && actor.getRole() != UserRole.STAFF)) {
            throw new SecurityException("Admin or Campus Staff privileges required.");
        }
    }

    private void requireAdminOrStaffOrReporter(User actor, String itemId) {
        if (actor == null) throw new SecurityException("Authentication required.");
        if (actor.getRole() == UserRole.ADMIN || actor.getRole() == UserRole.STAFF) return;
        Item item = itemRepo.findById(itemId)
            .orElseThrow(() -> new NoSuchElementException("Item not found."));
        if (!actor.getId().equals(item.getReporterId())) {
            throw new SecurityException("You do not have permission to modify this listing.");
        }
    }
}
