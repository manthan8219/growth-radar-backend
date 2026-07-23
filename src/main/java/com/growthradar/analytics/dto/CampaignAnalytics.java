package com.growthradar.analytics.dto;

import java.util.UUID;

public record CampaignAnalytics(
        UUID campaignId,
        String campaignName,
        int totalDiscovered,
        int totalAudited,
        int totalScored,
        int hotLeads,
        int warmLeads,
        int coldLeads,
        int reportsGenerated,
        int outreachSent,
        int outreachReplied,
        double conversionRate
) {}
