package com.growthradar.campaign.dto;

import com.growthradar.campaign.domain.CampaignStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * Lightweight Campaign projection used for list endpoints (GET /campaigns).
 * Avoids over-fetching by omitting heavy fields like criteria details.
 */
public record CampaignSummaryResponse(
        UUID id,
        String name,
        CampaignStatus status,
        String category,
        String location,
        int discoveredCount,
        int auditedCount,
        int scoredCount,
        Instant createdAt
) {}
