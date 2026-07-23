package com.growthradar.discovery.exception;

import com.growthradar.common.exception.GrowthRadarException;
import org.springframework.http.HttpStatus;

public class DiscoveryException extends GrowthRadarException {

    public DiscoveryException(String message) {
        super(HttpStatus.INTERNAL_SERVER_ERROR, "DISCOVERY_FAILED", message);
    }

    public DiscoveryException(String message, Throwable cause) {
        super(HttpStatus.INTERNAL_SERVER_ERROR, "DISCOVERY_FAILED", message, cause);
    }
}
