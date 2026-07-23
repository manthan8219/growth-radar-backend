package com.growthradar.scoring.dto;

public record ScoreBreakdown(
        int websitePresenceScore,    // Has website at all? Basic presence (0-20)
        int performanceScore,        // Load time, TTFB (0-20)
        int seoScore,                // Meta tags, H1, sitemap (0-20)
        int mobileScore,             // Mobile-friendly (0-15)
        int securityScore,           // SSL, HTTPS (0-10)
        int conversionScore,         // Contact form, phone, CTA (0-15)
        String notes
) {}
