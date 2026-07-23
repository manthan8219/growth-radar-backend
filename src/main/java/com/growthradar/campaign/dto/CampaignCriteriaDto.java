package com.growthradar.campaign.dto;

/**
 * DTO representing the {@link com.growthradar.campaign.domain.CampaignCriteria} value object
 * in API responses. Keeps the domain model decoupled from the API contract.
 */
public record CampaignCriteriaDto(
        String category,
        String location,
        Integer radiusKm,
        Integer maxResults,
        String searchQuery
) {}
