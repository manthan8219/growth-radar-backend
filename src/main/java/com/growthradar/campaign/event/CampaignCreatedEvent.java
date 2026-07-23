package com.growthradar.campaign.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Domain event published when a new Campaign is persisted in DRAFT state.
 *
 * <p>Immutable by design — records are suitable here because events represent
 * something that <em>happened</em> and must never be mutated after publication.
 *
 * <p>Published via {@link org.springframework.context.ApplicationEventPublisher}.
 * Future migration to Kafka requires only a change to the publisher implementation.
 */
public record CampaignCreatedEvent(UUID campaignId, Instant occurredAt) {

    public CampaignCreatedEvent {
        Objects.requireNonNull(campaignId, "campaignId must not be null");
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }
}
