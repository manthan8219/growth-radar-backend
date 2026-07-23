package com.growthradar.campaign.sse;

import java.util.UUID;

/**
 * Payload sent over SSE to the browser on every campaign progress update.
 */
public record CampaignProgressDto(
        UUID   id,
        String status,
        int    discoveredCount,
        int    auditedCount,
        int    scoredCount
) {}
