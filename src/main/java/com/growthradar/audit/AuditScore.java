package com.growthradar.audit;

import java.util.List;

/**
 * Computed opportunity assessment — produced by either the LLM analyzer or the heuristic scorer.
 */
public record AuditScore(
        int score,
        String tier,           // "HOT" | "WARM" | "COLD"
        String summary,
        List<String> issues
) {}
