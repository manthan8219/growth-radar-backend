package com.growthradar.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Base exception for all application-specific exceptions.
 * Every module-level exception should extend this.
 */
public class GrowthRadarException extends RuntimeException {

    private final HttpStatus status;
    private final String errorCode;

    public GrowthRadarException(HttpStatus status, String errorCode, String message) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }

    public GrowthRadarException(HttpStatus status, String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
        this.errorCode = errorCode;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
