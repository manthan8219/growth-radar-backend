package com.growthradar.scoring.exception;

import com.growthradar.common.exception.GrowthRadarException;
import org.springframework.http.HttpStatus;

public class ScoringException extends GrowthRadarException {

    public ScoringException(String message) {
        super(HttpStatus.INTERNAL_SERVER_ERROR, "SCORING_FAILED", message);
    }
}
