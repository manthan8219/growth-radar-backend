package com.growthradar.audit;

import com.growthradar.business.entity.Business;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Produces an {@link AuditScore} using the configured LLM, with automatic fallback
 * to {@link HeuristicScorer} if no LLM is available or the call fails.
 */
@Slf4j
@Component
public class WebsiteAuditAnalyzer {

    private final ChatClient       chatClient;      // null when no LLM configured
    private final HeuristicScorer  heuristicScorer;

    public WebsiteAuditAnalyzer(
            @Nullable @Qualifier("auditChatClient") ChatClient chatClient,
            HeuristicScorer heuristicScorer) {
        this.chatClient      = chatClient;
        this.heuristicScorer = heuristicScorer;
        if (chatClient != null) {
            log.info("[AI] WebsiteAuditAnalyzer initialised with LLM provider");
        } else {
            log.info("[AI] WebsiteAuditAnalyzer initialised in heuristic-only mode");
        }
    }

    public boolean isLlmEnabled() {
        return chatClient != null;
    }

    /**
     * Analyse a business website and return an opportunity score.
     * Uses LLM if available, otherwise falls back to heuristic scoring.
     */
    public AuditScore analyze(Business business, String websiteStatus, WebsiteSignals signals) {
        if (!isLlmEnabled() || signals == null) {
            return heuristicScorer.score(websiteStatus, signals != null ? signals
                    : new WebsiteSignals(false, false, false, false, false, false, List.of(), null, ""));
        }

        try {
            String prompt = buildPrompt(business, signals);
            LlmAuditResult result = chatClient.prompt()
                    .user(prompt)
                    .call()
                    .entity(LlmAuditResult.class);

            if (result == null) throw new IllegalStateException("LLM returned null");

            log.debug("[AI] LLM scored business {} — score={}, tier={}",
                    business.getId(), result.opportunityScore(), result.opportunityTier());

            return new AuditScore(
                    Math.max(0, Math.min(100, result.opportunityScore())),
                    normaliseTier(result.opportunityTier()),
                    result.summary(),
                    result.issuesFound() != null ? result.issuesFound() : List.of()
            );

        } catch (Exception e) {
            log.warn("[AI] LLM call failed for business {} — falling back to heuristic: {}",
                    business.getId(), e.getMessage());
            return heuristicScorer.score(websiteStatus, signals);
        }
    }

    // ── Prompt construction ───────────────────────────────────────────────────

    private String buildPrompt(Business business, WebsiteSignals signals) {
        String signalsSummary = buildSignalsSummary(signals);
        String excerpt = signals.bodyExcerpt() != null
                ? signals.bodyExcerpt().substring(0, Math.min(signals.bodyExcerpt().length(), 1500))
                : "(not available)";

        return """
            You are an expert web analyst for a B2B sales intelligence tool targeting web/digital agencies.
            Analyse the following business website data and assess the opportunity for selling web or digital services.

            BUSINESS:
            - Name: %s
            - Category: %s
            - Location: %s
            - Website: %s

            DETECTED SIGNALS:
            %s

            WEBSITE CONTENT EXCERPT:
            %s

            Return a JSON object with EXACTLY these fields:
            {
              "opportunityScore": <integer 0-100, higher = more opportunity for digital services>,
              "opportunityTier": <"HOT" if >=65, "WARM" if 35-64, "COLD" if <35>,
              "summary": <2-3 sentences describing the opportunity, mention specific gaps>,
              "issuesFound": [<list of specific website problems>],
              "strengths": [<list of things the website does well>]
            }

            Scoring guide: 100 = no website, 85+ = unreachable, 65-84 = many critical gaps (HOT lead),
            35-64 = some gaps (WARM), <35 = reasonably good website (COLD lead for web services).
            Respond with valid JSON only, no markdown, no explanation.
            """.formatted(
                nvl(business.getName()),
                nvl(business.getCategory()),
                nvl(business.getCity()),
                nvl(business.getWebsiteUrl()),
                signalsSummary,
                excerpt
        );
    }

    private String buildSignalsSummary(WebsiteSignals s) {
        return String.format(
            """
            - HTTPS: %s
            - Meta description: %s
            - H1 heading: %s
            - Phone on site: %s
            - Contact form: %s
            - Analytics (GA/GTM): %s
            - Social platforms: %s
            - CMS platform: %s
            """,
            s.httpsEnabled() ? "Yes" : "No",
            s.hasMetaDesc()  ? "Yes" : "No",
            s.hasH1()        ? "Yes" : "No",
            s.hasPhoneOnSite() ? "Yes" : "No",
            s.hasContactForm() ? "Yes" : "No",
            s.hasAnalytics() ? "Yes" : "No",
            s.socialPlatforms().isEmpty() ? "None detected"
                    : s.socialPlatforms().stream().map(String::toUpperCase).collect(Collectors.joining(", ")),
            s.cmsPlatform() != null ? s.cmsPlatform() : "Unknown"
        );
    }

    private String normaliseTier(String raw) {
        if (raw == null) return "WARM";
        return switch (raw.toUpperCase()) {
            case "HOT"  -> "HOT";
            case "COLD" -> "COLD";
            default     -> "WARM";
        };
    }

    private String nvl(String s) {
        return s != null ? s : "Unknown";
    }
}
