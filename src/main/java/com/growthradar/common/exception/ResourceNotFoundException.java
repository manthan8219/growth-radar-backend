package com.growthradar.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when a requested resource does not exist.
 * Module-specific not-found exceptions should extend this.
 */
public class ResourceNotFoundException extends GrowthRadarException {

    public ResourceNotFoundException(String resourceType, Object id) {
        super(
            HttpStatus.NOT_FOUND,
            "RESOURCE_NOT_FOUND",
            resourceType + " not found with id: " + id
        );
    }

    public ResourceNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", message);
    }
}
