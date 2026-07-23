package com.growthradar.scoring.service;

import com.growthradar.scoring.dto.OpportunityScore;

import java.util.UUID;

public interface ScoringService {

    /**
     * Calculate and persist the opportunity score for an audited business.
     */
    OpportunityScore score(UUID businessId);
}
