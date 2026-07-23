package com.growthradar.audit;

import java.util.List;

/**
 * Signals extracted from a single jsoup HTTP fetch.
 * All detection is done from the HTML document — no extra HTTP calls.
 */
public record WebsiteSignals(
        boolean httpsEnabled,
        boolean hasMetaDesc,
        boolean hasH1,
        boolean hasPhoneOnSite,
        boolean hasContactForm,
        boolean hasAnalytics,
        List<String> socialPlatforms,
        String cmsPlatform,
        String bodyExcerpt          // first 1500 chars of visible text for LLM
) {}
