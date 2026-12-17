package com.campus.lostfound.service;

import com.campus.lostfound.model.Enums.ItemStatus;
import com.campus.lostfound.model.Enums.ReportType;
import com.campus.lostfound.model.Item;
import com.campus.lostfound.repository.ItemRepository;

import java.util.*;

/**
 * Extensible automatic matching service connecting LOST and FOUND reports
 * using category, keyword overlap, campus location, and date proximity.
 */
public class MatchService {

    private static final Set<String> STOP_WORDS = Set.of(
        "the", "and", "for", "with", "near", "from", "this", "that", "lost", "found", "item", "campus"
    );

    private final ItemRepository itemRepo;

    public MatchService(ItemRepository itemRepo) {
        this.itemRepo = itemRepo;
    }

    public List<Map<String, Object>> findPotentialMatches(Item target, int limit) {
        if (target == null) return List.of();
        ReportType oppositeType = (target.getReportType() == ReportType.LOST) ? ReportType.FOUND : ReportType.LOST;
        Set<String> targetTokens = tokenize(target.getTitle() + " " + target.getDescription() + " " + target.getDistinguishingMarks());

        List<ScoredMatch> scored = new ArrayList<>();
        for (Item candidate : itemRepo.findAll()) {
            if (candidate.getId().equals(target.getId())) continue;
            if (candidate.getReportType() != oppositeType) continue;
            if (candidate.getStatus() == ItemStatus.RECOVERED) continue;

            int score = 0;
            List<String> reasons = new ArrayList<>();

            if (target.getCategory() != null && target.getCategory().equalsIgnoreCase(candidate.getCategory())) {
                score += 40;
                reasons.add("Same category");
            }
            if (target.getLocation() != null && target.getLocation().equalsIgnoreCase(candidate.getLocation())) {
                score += 25;
                reasons.add("Same campus zone");
            }
            Set<String> candidateTokens = tokenize(candidate.getTitle() + " " + candidate.getDescription() + " " + candidate.getDistinguishingMarks());
            long overlap = targetTokens.stream().filter(candidateTokens::contains).count();
            if (overlap > 0) {
                score += (int) Math.min(35, overlap * 15);
                reasons.add("Matching keywords (" + overlap + ")");
            }

            if (score >= 30) {
                scored.add(new ScoredMatch(candidate, Math.min(score, 99), String.join(" • ", reasons)));
            }
        }

        scored.sort((a, b) -> Integer.compare(b.score, a.score));
        List<Map<String, Object>> results = new ArrayList<>();
        for (int i = 0; i < Math.min(limit, scored.size()); i++) {
            ScoredMatch sm = scored.get(i);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("itemId", sm.item.getId());
            m.put("title", sm.item.getTitle());
            m.put("reportType", sm.item.getReportType().name());
            m.put("category", sm.item.getCategory());
            m.put("location", sm.item.getLocation());
            m.put("eventDate", sm.item.getEventDate());
            m.put("status", sm.item.getStatus().name());
            m.put("matchScore", sm.score);
            m.put("matchReason", sm.reason);
            results.add(m);
        }
        return results;
    }

    private Set<String> tokenize(String text) {
        if (text == null) return Set.of();
        Set<String> tokens = new HashSet<>();
        for (String raw : text.toLowerCase().split("[^a-z0-9]+")) {
            if (raw.length() >= 3 && !STOP_WORDS.contains(raw)) {
                tokens.add(raw);
            }
        }
        return tokens;
    }

    private record ScoredMatch(Item item, int score, String reason) {}
}
