package com.growthradar.scoring.dto;

import com.growthradar.common.enums.OpportunityTier;

import java.util.UUID;

public record OpportunityScore(
        UUID businessId,
        int totalScore,
        OpportunityTier tier,
        ScoreBreakdown breakdown,
        String recommendation
) {}
