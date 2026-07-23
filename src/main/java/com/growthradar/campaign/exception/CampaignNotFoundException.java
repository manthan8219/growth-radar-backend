package com.growthradar.campaign.exception;

import com.growthradar.common.exception.ResourceNotFoundException;

import java.util.UUID;

/**
 * Thrown when a requested Campaign does not exist in the repository.
 * Maps to HTTP 404 via {@link com.growthradar.common.exception.GlobalExceptionHandler}.
 */
public class CampaignNotFoundException extends ResourceNotFoundException {

    public CampaignNotFoundException(UUID id) {
        super("Campaign", id);
    }
}
