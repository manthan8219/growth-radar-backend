package com.growthradar.discovery.dto;

import java.util.List;
import java.util.UUID;

public record DiscoveryResult(
        UUID campaignId,
        String provider,
        int requested,
        int discovered,
        List<DiscoveredBusiness> businesses
) {}
