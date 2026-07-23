package com.growthradar.audit;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Rule-based fallback scorer used when no LLM is configured.
 * Higher score = more website problems = hotter lead.
 */
@Component
public class HeuristicScorer {

    public AuditScore score(String websiteStatus, WebsiteSignals signals) {
        if ("NO_WEBSITE".equals(websiteStatus)) {
            return new AuditScore(100, "HOT",
                "No website found — maximum opportunity for web services.",
                List.of("No website"));
        }
        if ("DEAD".equals(websiteStatus)) {
            return new AuditScore(85, "HOT",
                "Website is unreachable — strong signal of neglected web presence.",
                List.of("Website unreachable (HTTP error)"));
        }
        if ("TIMEOUT".equals(websiteStatus)) {
            return new AuditScore(70, "WARM",
                "Website timed out — likely slow or poorly configured server.",
                List.of("Website timed out"));
        }

        // LIVE — compute from signals
        int score = 0;
        List<String> issues = new ArrayList<>();

        if (!signals.httpsEnabled())     { score += 20; issues.add("No HTTPS"); }
        if (!signals.hasMetaDesc())      { score += 15; issues.add("No meta description (SEO gap)"); }
        if (!signals.hasH1())            { score += 10; issues.add("No H1 heading"); }
        if (!signals.hasPhoneOnSite())   { score += 20; issues.add("No contact information found"); }
        if (signals.socialPlatforms().isEmpty()) { score += 15; issues.add("No social media links"); }
        if (!signals.hasAnalytics())     { score += 10; issues.add("No analytics detected"); }
        if (!signals.hasContactForm())   { score += 10; issues.add("No contact form"); }

        score = Math.min(score, 100);
        String tier = score >= 65 ? "HOT" : score >= 35 ? "WARM" : "COLD";
        String summary = buildHeuristicSummary(score, issues);

        return new AuditScore(score, tier, summary, issues);
    }

    private String buildHeuristicSummary(int score, List<String> issues) {
        if (issues.isEmpty()) return "Website appears well-maintained with no major gaps detected.";
        return String.format("Opportunity score: %d/100. Key gaps: %s.",
                score, String.join(", ", issues.subList(0, Math.min(3, issues.size()))));
    }
}
