package com.growthradar.campaign.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Partial-update request for a Campaign. All fields are optional.
 * Only non-null fields are applied. Campaigns must be in DRAFT state to be updated.
 */
public record UpdateCampaignRequest(

        @Size(min = 2, max = 255)
        String name,

        @Size(max = 2000)
        String description,

        @Size(max = 100)
        String category,

        @Size(max = 255)
        String location,

        @Positive @Max(500)
        Integer radiusKm,

        @Positive @Max(10_000)
        Integer maxResults,

        @Size(max = 255)
        String searchQuery

) {}
