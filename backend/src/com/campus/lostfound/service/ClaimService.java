package com.campus.lostfound.service;

import com.campus.lostfound.model.*;
import com.campus.lostfound.model.Enums.*;
import com.campus.lostfound.repository.*;
import com.campus.lostfound.util.SecurityUtil;

import java.util.*;

/**
 * Manages claim submission, ownership verification, rejection, and physical handover tracking.
 */
public class ClaimService {

    private final ClaimRepository claimRepo;
    private final ItemRepository itemRepo;
    private final UserRepository userRepo;
    private final StatusHistoryRepository historyRepo;

    public ClaimService(ClaimRepository claimRepo, ItemRepository itemRepo,
                        UserRepository userRepo, StatusHistoryRepository historyRepo) {
        this.claimRepo = claimRepo;
        this.itemRepo = itemRepo;
        this.userRepo = userRepo;
        this.historyRepo = historyRepo;
    }

    public Map<String, Object> submitClaim(User claimant, String itemId, String proofDetails, String contactNote) {
        Item item = itemRepo.findById(itemId)
            .orElseThrow(() -> new NoSuchElementException("Item not found."));

        if (item.getStatus() == ItemStatus.RECOVERED) {
            throw new IllegalArgumentException("This item has already been verified and recovered.");
        }
        if (proofDetails == null || proofDetails.trim().length() < 8) {
            throw new IllegalArgumentException("Please provide identifying details or proof (at least 8 characters).");
        }

        boolean alreadyPending = claimRepo.findByItemId(itemId).stream()
            .anyMatch(c -> c.getClaimantId().equals(claimant.getId()) && c.getClaimStatus() == ClaimStatus.PENDING);
        if (alreadyPending) {
            throw new IllegalArgumentException("You already have a pending claim for this item.");
        }

        String now = SecurityUtil.nowTimestamp();
        Claim claim = new Claim(
            SecurityUtil.newId("clm"),
            itemId,
            claimant.getId(),
            proofDetails.trim(),
            contactNote == null ? "" : contactNote.trim(),
            ClaimStatus.PENDING,
            null,
            null,
            now,
            now
        );
        claimRepo.save(claim);

        if (item.getStatus() == ItemStatus.OPEN) {
            String prev = item.getStatus().name();
            item.setStatus(ItemStatus.CLAIM_PENDING);
            item.setUpdatedAt(now);
            itemRepo.save(item);

            historyRepo.save(new StatusHistory(
                SecurityUtil.newId("hst"),
                itemId,
                prev,
                ItemStatus.CLAIM_PENDING.name(),
                claimant.getId(),
                "Claim submitted by " + claimant.getFullName() + " awaiting verification.",
                now
            ));
        }

        return enrichClaim(claim);
    }

    public Map<String, Object> updateClaimStatus(User actor, String claimId, String targetStatusStr, String handoverNotes) {
        Claim claim = claimRepo.findById(claimId)
            .orElseThrow(() -> new NoSuchElementException("Claim not found."));
        Item item = itemRepo.findById(claim.getItemId())
            .orElseThrow(() -> new NoSuchElementException("Associated item not found."));

        boolean allowed = actor.getRole() == UserRole.ADMIN
            || actor.getRole() == UserRole.STAFF
            || actor.getId().equals(item.getReporterId());
        if (!allowed) {
            throw new SecurityException("Only the item reporter, campus staff, or admin can verify or update claims.");
        }

        ClaimStatus newClaimStatus = ClaimStatus.fromString(targetStatusStr);
        String now = SecurityUtil.nowTimestamp();
        claim.setClaimStatus(newClaimStatus);
        claim.setVerifiedBy(actor.getId());
        if (handoverNotes != null && !handoverNotes.isBlank()) {
            claim.setHandoverNotes(handoverNotes.trim());
        }
        claim.setUpdatedAt(now);
        claimRepo.save(claim);

        String prevItemStatus = item.getStatus().name();
        if (newClaimStatus == ClaimStatus.HANDED_OVER) {
            item.setStatus(ItemStatus.RECOVERED);
            item.setUpdatedAt(now);
            itemRepo.save(item);
            historyRepo.save(new StatusHistory(
                SecurityUtil.newId("hst"),
                item.getId(),
                prevItemStatus,
                ItemStatus.RECOVERED.name(),
                actor.getId(),
                (handoverNotes != null && !handoverNotes.isBlank())
                    ? "Verified & handed over: " + handoverNotes.trim()
                    : "Ownership verified and physical handover completed.",
                now
            ));
        } else if (newClaimStatus == ClaimStatus.VERIFIED) {
            if (item.getStatus() == ItemStatus.OPEN) {
                item.setStatus(ItemStatus.CLAIM_PENDING);
                item.setUpdatedAt(now);
                itemRepo.save(item);
            }
            historyRepo.save(new StatusHistory(
                SecurityUtil.newId("hst"),
                item.getId(),
                prevItemStatus,
                item.getStatus().name(),
                actor.getId(),
                "Ownership claim verified by " + actor.getFullName() + ". Ready for handover.",
                now
            ));
        } else if (newClaimStatus == ClaimStatus.REJECTED) {
            boolean hasActiveClaim = claimRepo.findByItemId(item.getId()).stream()
                .anyMatch(c -> !c.getId().equals(claimId)
                    && (c.getClaimStatus() == ClaimStatus.PENDING || c.getClaimStatus() == ClaimStatus.VERIFIED));
            if (!hasActiveClaim && item.getStatus() != ItemStatus.RECOVERED) {
                item.setStatus(ItemStatus.OPEN);
                item.setUpdatedAt(now);
                itemRepo.save(item);
                historyRepo.save(new StatusHistory(
                    SecurityUtil.newId("hst"),
                    item.getId(),
                    prevItemStatus,
                    ItemStatus.OPEN.name(),
                    actor.getId(),
                    "Claim rejected; item reopened for campus search.",
                    now
                ));
            }
        }

        return enrichClaim(claim);
    }

    public List<Map<String, Object>> getClaimsForUser(String userId) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Claim c : claimRepo.findByClaimantId(userId)) {
            out.add(enrichClaim(c));
        }
        return out;
    }

    public List<Map<String, Object>> getAllClaimsEnriched() {
        List<Claim> all = new ArrayList<>(claimRepo.findAll());
        all.sort(Comparator.comparing(Claim::getCreatedAt, Comparator.nullsLast(String::compareTo)).reversed());
        List<Map<String, Object>> out = new ArrayList<>();
        for (Claim c : all) {
            out.add(enrichClaim(c));
        }
        return out;
    }

    public Map<String, Object> enrichClaim(Claim c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("itemId", c.getItemId());
        m.put("claimantId", c.getClaimantId());
        m.put("proofDetails", c.getProofDetails());
        m.put("contactNote", c.getContactNote());
        m.put("claimStatus", c.getClaimStatus().name());
        m.put("handoverNotes", c.getHandoverNotes());
        m.put("verifiedBy", c.getVerifiedBy());
        m.put("createdAt", c.getCreatedAt());
        m.put("updatedAt", c.getUpdatedAt());

        itemRepo.findById(c.getItemId()).ifPresent(it -> {
            m.put("itemTitle", it.getTitle());
            m.put("itemType", it.getReportType().name());
            m.put("itemLocation", it.getLocation());
            m.put("itemStatus", it.getStatus().name());
        });
        userRepo.findById(c.getClaimantId()).ifPresent(u -> {
            m.put("claimantName", u.getFullName());
            m.put("claimantEmail", u.getCollegeEmail());
            m.put("claimantDepartment", u.getDepartment());
        });
        if (c.getVerifiedBy() != null) {
            userRepo.findById(c.getVerifiedBy()).ifPresent(u -> m.put("verifiedByName", u.getFullName()));
        }
        return m;
    }
}
