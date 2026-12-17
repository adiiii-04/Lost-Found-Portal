package com.campus.lostfound.service;

import com.campus.lostfound.model.*;
import com.campus.lostfound.model.Enums.*;
import com.campus.lostfound.repository.*;
import com.campus.lostfound.util.SecurityUtil;

import java.util.*;

/**
 * Core business logic for creating, searching, filtering, and inspecting campus items.
 */
public class ItemService {

    private final ItemRepository itemRepo;
    private final UserRepository userRepo;
    private final ImageRepository imageRepo;
    private final ClaimRepository claimRepo;
    private final StatusHistoryRepository historyRepo;
    private final ImageService imageService;
    private final MatchService matchService;

    public ItemService(ItemRepository itemRepo, UserRepository userRepo, ImageRepository imageRepo,
                       ClaimRepository claimRepo, StatusHistoryRepository historyRepo,
                       ImageService imageService, MatchService matchService) {
        this.itemRepo = itemRepo;
        this.userRepo = userRepo;
        this.imageRepo = imageRepo;
        this.claimRepo = claimRepo;
        this.historyRepo = historyRepo;
        this.imageService = imageService;
        this.matchService = matchService;
    }

    public Map<String, Object> createItem(User reporter, String reportTypeStr, String title, String category,
                                          String location, String eventDate, String description,
                                          String distinguishingMarks, String imageId, String qrTagCode) {
        ReportType reportType = ReportType.fromString(reportTypeStr);
        if (title == null || title.trim().length() < 2) {
            throw new IllegalArgumentException("Item name must be at least 2 characters.");
        }
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("Category is required.");
        }
        if (location == null || location.isBlank()) {
            throw new IllegalArgumentException("Campus location is required.");
        }
        if (eventDate == null || eventDate.isBlank()) {
            throw new IllegalArgumentException("Date lost or found is required.");
        }
        if (description == null || description.trim().length() < 8) {
            throw new IllegalArgumentException("Please provide a short description (at least 8 characters).");
        }

        String now = SecurityUtil.nowTimestamp();
        String itemId = SecurityUtil.newId("itm");
        Item item = new Item(
            itemId,
            reportType,
            title.trim(),
            category.trim(),
            location.trim(),
            eventDate.trim(),
            description.trim(),
            distinguishingMarks == null ? "" : distinguishingMarks.trim(),
            ItemStatus.OPEN,
            reporter.getId(),
            (imageId != null && !imageId.isBlank()) ? imageId.trim() : null,
            (qrTagCode != null && !qrTagCode.isBlank()) ? qrTagCode.trim() : null,
            now,
            now
        );

        itemRepo.save(item);
        imageService.linkImageToItem(item.getImageId(), itemId);

        historyRepo.save(new StatusHistory(
            SecurityUtil.newId("hst"),
            itemId,
            null,
            ItemStatus.OPEN.name(),
            reporter.getId(),
            (reportType == ReportType.LOST ? "Lost" : "Found") + " item reported at " + item.getLocation() + ".",
            now
        ));

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("item", toItemDetailMap(item, reporter));
        response.put("potentialMatches", matchService.findPotentialMatches(item, 3));
        return response;
    }

    public List<Map<String, Object>> searchItems(String query, String reportTypeFilter,
                                                 String categoryFilter, String statusFilter,
                                                 String locationFilter, String sortOrder) {
        String q = (query == null) ? "" : query.trim().toLowerCase();
        String typeF = (reportTypeFilter == null) ? "" : reportTypeFilter.trim().toUpperCase();
        String catF = (categoryFilter == null) ? "" : categoryFilter.trim().toLowerCase();
        String statusF = (statusFilter == null) ? "" : statusFilter.trim().toUpperCase().replace(" ", "_");
        String locF = (locationFilter == null) ? "" : locationFilter.trim().toLowerCase();

        List<Item> matched = new ArrayList<>();
        for (Item item : itemRepo.findAll()) {
            if (!typeF.isEmpty() && !typeF.equals("ALL") && !item.getReportType().name().equals(typeF)) {
                continue;
            }
            if (!catF.isEmpty() && !catF.equals("all") && !item.getCategory().toLowerCase().equals(catF)) {
                continue;
            }
            if (!statusF.isEmpty() && !statusF.equals("ALL") && !item.getStatus().name().equals(statusF)) {
                continue;
            }
            if (!locF.isEmpty() && !locF.equals("all") && !item.getLocation().toLowerCase().contains(locF)) {
                continue;
            }
            if (!q.isEmpty()) {
                String haystack = (
                    item.getTitle() + " " +
                    item.getCategory() + " " +
                    item.getLocation() + " " +
                    item.getDescription() + " " +
                    (item.getDistinguishingMarks() == null ? "" : item.getDistinguishingMarks())
                ).toLowerCase();
                if (!haystack.contains(q)) {
                    continue;
                }
            }
            matched.add(item);
        }

        Comparator<Item> comparator = Comparator.comparing(Item::getCreatedAt, Comparator.nullsLast(String::compareTo));
        if (!"oldest".equalsIgnoreCase(sortOrder)) {
            comparator = comparator.reversed();
        }
        matched.sort(comparator);

        List<Map<String, Object>> result = new ArrayList<>();
        for (Item item : matched) {
            result.add(toItemSummaryMap(item));
        }
        return result;
    }

    public Optional<Map<String, Object>> getItemDetail(String itemId, User viewer) {
        return itemRepo.findById(itemId).map(item -> toItemDetailMap(item, viewer));
    }

    public List<Map<String, Object>> getMatchesForItem(String itemId) {
        Item item = itemRepo.findById(itemId)
            .orElseThrow(() -> new NoSuchElementException("Item not found: " + itemId));
        return matchService.findPotentialMatches(item, 4);
    }

    public Map<String, Object> toItemSummaryMap(Item item) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", item.getId());
        m.put("reportType", item.getReportType().name());
        m.put("title", item.getTitle());
        m.put("category", item.getCategory());
        m.put("location", item.getLocation());
        m.put("eventDate", item.getEventDate());
        m.put("description", item.getDescription());
        m.put("distinguishingMarks", item.getDistinguishingMarks());
        m.put("status", item.getStatus().name());
        m.put("statusLabel", item.getStatus().displayLabel());
        m.put("reporterId", item.getReporterId());
        m.put("qrTagCode", item.getQrTagCode());
        m.put("createdAt", item.getCreatedAt());
        m.put("updatedAt", item.getUpdatedAt());

        userRepo.findById(item.getReporterId()).ifPresent(u -> {
            m.put("reporterName", u.getFullName());
            m.put("reporterRole", u.getRole().name());
            m.put("reporterDepartment", u.getDepartment());
        });

        String imageUrl = resolveImageUrl(item);
        m.put("imageUrl", imageUrl);
        m.put("imageId", item.getImageId());

        List<Claim> claims = claimRepo.findByItemId(item.getId());
        m.put("claimCount", claims.size());
        m.put("pendingClaimCount", claims.stream().filter(c -> c.getClaimStatus() == ClaimStatus.PENDING).count());
        return m;
    }

    public Map<String, Object> toItemDetailMap(Item item, User viewer) {
        Map<String, Object> m = toItemSummaryMap(item);

        boolean canModerate = viewer != null && (
            viewer.getRole() == UserRole.ADMIN ||
            viewer.getRole() == UserRole.STAFF ||
            viewer.getId().equals(item.getReporterId())
        );
        m.put("canManageClaims", canModerate);

        userRepo.findById(item.getReporterId()).ifPresent(u -> {
            m.put("reporterEmail", u.getCollegeEmail());
        });

        List<Claim> claims = claimRepo.findByItemId(item.getId());
        List<Map<String, Object>> claimViews = new ArrayList<>();
        for (Claim c : claims) {
            boolean isClaimant = viewer != null && viewer.getId().equals(c.getClaimantId());
            if (!canModerate && !isClaimant) {
                // Public viewers see masked claim summary for transparency without leaking private proof text
                Map<String, Object> masked = new LinkedHashMap<>();
                masked.put("id", c.getId());
                masked.put("claimStatus", c.getClaimStatus().name());
                masked.put("createdAt", c.getCreatedAt());
                masked.put("masked", true);
                userRepo.findById(c.getClaimantId()).ifPresent(cu -> masked.put("claimantName", cu.getFullName()));
                claimViews.add(masked);
                continue;
            }
            claimViews.add(enrichClaim(c));
        }
        m.put("claims", claimViews);

        List<Map<String, Object>> historyViews = new ArrayList<>();
        for (StatusHistory h : historyRepo.findByItemId(item.getId())) {
            Map<String, Object> hm = new LinkedHashMap<>();
            hm.put("id", h.getId());
            hm.put("previousStatus", h.getPreviousStatus());
            hm.put("newStatus", h.getNewStatus());
            hm.put("note", h.getNote());
            hm.put("createdAt", h.getCreatedAt());
            userRepo.findById(h.getChangedBy()).ifPresent(u -> hm.put("changedByName", u.getFullName()));
            historyViews.add(hm);
        }
        m.put("statusHistory", historyViews);
        m.put("potentialMatches", matchService.findPotentialMatches(item, 3));
        return m;
    }

    private Map<String, Object> enrichClaim(Claim c) {
        Map<String, Object> cm = new LinkedHashMap<>();
        cm.put("id", c.getId());
        cm.put("itemId", c.getItemId());
        cm.put("claimantId", c.getClaimantId());
        cm.put("proofDetails", c.getProofDetails());
        cm.put("contactNote", c.getContactNote());
        cm.put("claimStatus", c.getClaimStatus().name());
        cm.put("handoverNotes", c.getHandoverNotes());
        cm.put("verifiedBy", c.getVerifiedBy());
        cm.put("createdAt", c.getCreatedAt());
        cm.put("updatedAt", c.getUpdatedAt());
        userRepo.findById(c.getClaimantId()).ifPresent(cu -> {
            cm.put("claimantName", cu.getFullName());
            cm.put("claimantEmail", cu.getCollegeEmail());
            cm.put("claimantDepartment", cu.getDepartment());
        });
        if (c.getVerifiedBy() != null) {
            userRepo.findById(c.getVerifiedBy()).ifPresent(vu -> cm.put("verifiedByName", vu.getFullName()));
        }
        return cm;
    }

    private String resolveImageUrl(Item item) {
        if (item.getImageId() != null) {
            Optional<ItemImage> byId = imageRepo.findById(item.getImageId());
            if (byId.isPresent()) return byId.get().getFilePath();
        }
        return imageRepo.findByItemId(item.getId()).map(ItemImage::getFilePath).orElse(null);
    }
}
