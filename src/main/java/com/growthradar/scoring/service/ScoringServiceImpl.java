package com.growthradar.scoring.service;

import com.growthradar.common.enums.OpportunityTier;
import com.growthradar.scoring.dto.OpportunityScore;
import com.growthradar.scoring.dto.ScoreBreakdown;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Scoring service placeholder.
 * Scoring algorithm will be implemented once the audit data model is finalized.
 * The scoring dimensions (performance, SEO, mobile, conversion) are defined in ScoreBreakdown.
 */
@Slf4j
@Service
public class ScoringServiceImpl implements ScoringService {

    @Override
    public OpportunityScore score(UUID businessId) {
        log.info("Scoring requested for business {} — not yet implemented", businessId);
        // TODO: load completed audit, apply weighted scoring across all dimensions
        ScoreBreakdown breakdown = new ScoreBreakdown(0, 0, 0, 0, 0, 0,
                "Scoring algorithm not yet implemented");
        return new OpportunityScore(businessId, 0, OpportunityTier.UNKNOWN, breakdown,
                "Scoring not yet implemented");
    }
}
