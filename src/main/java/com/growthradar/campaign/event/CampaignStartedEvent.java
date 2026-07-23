package com.growthradar.campaign.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Domain event published when a Campaign transitions to RUNNING state
 * and its workflow has been submitted to the workflow engine.
 *
 * <p>Listeners (e.g. analytics module) can react to this event without
 * coupling to the campaign service directly.
 */
public record CampaignStartedEvent(UUID campaignId, Instant startedAt) {

    public CampaignStartedEvent {
        Objects.requireNonNull(campaignId, "campaignId must not be null");
        Objects.requireNonNull(startedAt, "startedAt must not be null");
    }
}
