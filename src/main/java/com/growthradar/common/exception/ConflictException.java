package com.growthradar.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when an operation conflicts with current resource state.
 * Example: starting a campaign that is already running.
 */
public class ConflictException extends GrowthRadarException {

    public ConflictException(String message) {
        super(HttpStatus.CONFLICT, "STATE_CONFLICT", message);
    }

    public ConflictException(String errorCode, String message) {
        super(HttpStatus.CONFLICT, errorCode, message);
    }
}
