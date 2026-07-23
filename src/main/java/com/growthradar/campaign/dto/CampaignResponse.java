package com.growthradar.campaign.dto;

import com.growthradar.campaign.domain.CampaignStatus;
import com.growthradar.campaign.enums.DiscoveryProvider;

import java.time.Instant;
import java.util.UUID;

/**
 * Full Campaign representation returned by single-resource endpoints
 * (POST /campaigns, GET /campaigns/{id}, state-transition endpoints).
 */
public record CampaignResponse(
        UUID id,
        String name,
        String description,
        CampaignStatus status,
        CampaignCriteriaDto criteria,
        DiscoveryProvider discoveryProvider,
        int discoveredCount,
        int auditedCount,
        int scoredCount,
        Instant startedAt,
        Instant completedAt,
        Instant createdAt,
        Instant updatedAt
) {}
