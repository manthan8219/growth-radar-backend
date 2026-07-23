package com.growthradar.campaign.exception;

import com.growthradar.campaign.domain.CampaignStatus;
import com.growthradar.common.exception.ConflictException;

/**
 * Thrown when a Campaign operation is attempted in an incompatible lifecycle state.
 * Maps to HTTP 409 Conflict via {@link com.growthradar.common.exception.GlobalExceptionHandler}.
 *
 * <p>Example: calling {@code start()} on a COMPLETED campaign.
 */
public class InvalidCampaignStateException extends ConflictException {

    public InvalidCampaignStateException(CampaignStatus currentStatus, String operation) {
        super(
            "INVALID_CAMPAIGN_STATE",
            "Cannot perform '%s' on a campaign in state: %s".formatted(operation, currentStatus)
        );
    }
}
