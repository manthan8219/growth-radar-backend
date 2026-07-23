package com.growthradar.audit;

import java.util.List;

/**
 * Immutable result of a single business website audit.
 * Includes raw signals, LLM/heuristic score, and a human-readable summary.
 */
public record AuditResult(
        String          websiteStatus,    // LIVE | DEAD | TIMEOUT | NO_WEBSITE | ERROR
        String          websiteTitle,
        String          emailFound,
        WebsiteSignals  signals,          // null for non-LIVE statuses
        int             opportunityScore,
        String          opportunityTier,  // HOT | WARM | COLD | null
        String          summary,
        List<String>    issues
) {

    public static AuditResult noWebsite() {
        return new AuditResult("NO_WEBSITE", null, null, null, 100, "HOT",
                "No website found — maximum opportunity for web services.",
                List.of("No website"));
    }

    public static AuditResult dead() {
        return new AuditResult("DEAD", null, null, null, 85, "HOT",
                "Website unreachable — strong signal of neglected web presence.",
                List.of("Website unreachable (HTTP error)"));
    }

    public static AuditResult timeout() {
        return new AuditResult("TIMEOUT", null, null, null, 70, "WARM",
                "Website timed out — likely slow or poorly configured.",
                List.of("Website timed out"));
    }

    public static AuditResult error() {
        return new AuditResult("ERROR", null, null, null, 50, "WARM",
                "Website audit encountered an error.",
                List.of("Audit error"));
    }

    public static AuditResult live(String title, String email, WebsiteSignals signals, AuditScore score) {
        return new AuditResult("LIVE", trim(title), email, signals,
                score.score(), score.tier(), score.summary(), score.issues());
    }

    private static String trim(String s) {
        if (s == null) return null;
        s = s.trim();
        return s.isEmpty() ? null : (s.length() > 500 ? s.substring(0, 500) : s);
    }
}
