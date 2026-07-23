package com.growthradar.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when business-level validation fails (distinct from @Valid constraint violations).
 */
public class ValidationException extends GrowthRadarException {

    public ValidationException(String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, "VALIDATION_FAILED", message);
    }

    public ValidationException(String errorCode, String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, errorCode, message);
    }
}
