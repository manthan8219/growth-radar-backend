package com.growthradar.discovery.dto;

import java.util.List;
import java.util.UUID;

public record DiscoveryRequest(
        UUID campaignId,
        List<String> keywords,
        List<String> locations,
        Integer radiusKm,       // null = no radius constraint (text search); set = nearby search
        int maxResults,
        String providerName
) {}
