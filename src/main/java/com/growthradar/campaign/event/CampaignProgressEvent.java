package com.growthradar.campaign.event;

import java.util.UUID;

/**
 * Published whenever campaign progress changes — status transition or discovered count update.
 * Listeners use this to push SSE updates to connected clients.
 *
 * <p>Keep this a thin signal (campaignId only). Listeners re-fetch the campaign from DB
 * after the transaction commits so they always see the latest state.
 */
public record CampaignProgressEvent(UUID campaignId) {}
