package com.growthradar.analytics.exception;

import com.growthradar.common.exception.GrowthRadarException;
import org.springframework.http.HttpStatus;

public class AnalyticsException extends GrowthRadarException {

    public AnalyticsException(String message) {
        super(HttpStatus.INTERNAL_SERVER_ERROR, "ANALYTICS_FAILED", message);
    }
}
