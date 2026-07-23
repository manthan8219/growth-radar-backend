package com.growthradar.business.dto;

import com.growthradar.business.enums.BusinessStatus;
import com.growthradar.common.enums.OpportunityTier;

import java.util.UUID;

public record BusinessSummary(
        UUID id,
        UUID campaignId,
        String name,
        String category,
        String phone,
        String address,
        String city,
        String websiteUrl,
        Double googleRating,
        Integer reviewCount,
        String sourceProvider,
        BusinessStatus status,
        OpportunityTier opportunityTier,
        Integer opportunityScore,
        String websiteStatus,
        String websiteTitle
) {}
