package com.growthradar.business.dto;

import com.growthradar.business.enums.BusinessStatus;
import com.growthradar.common.enums.OpportunityTier;

import java.time.Instant;
import java.util.UUID;

public record BusinessResponse(
        UUID id,
        UUID campaignId,
        String name,
        String category,
        String phone,
        String email,
        String websiteUrl,
        String address,
        String city,
        String state,
        String country,
        String postalCode,
        Double latitude,
        Double longitude,
        Double googleRating,
        Integer reviewCount,
        BusinessStatus status,
        OpportunityTier opportunityTier,
        Integer opportunityScore,
        String sourceProvider,
        String websiteStatus,
        String websiteTitle,
        Instant auditedAt,
        Instant createdAt,
        Instant updatedAt,
        // Audit signal fields
        Boolean httpsEnabled,
        Boolean hasMetaDesc,
        Boolean hasH1,
        Boolean hasPhoneOnSite,
        Boolean hasContactForm,
        Boolean hasAnalytics,
        String socialLinks,
        String cmsPlatform,
        String auditSummary,
        String auditIssues
) {}
