package com.growthradar.discovery.service;

import com.growthradar.discovery.dto.DiscoveryResult;

import java.util.List;
import java.util.UUID;

public interface DiscoveryService {

    /**
     * Trigger business discovery for a campaign.
     * The implementation delegates to the campaign's configured provider.
     */
    DiscoveryResult discover(UUID campaignId);

    /**
     * List the names of all providers that are currently available and configured.
     */
    List<String> availableProviders();
}
