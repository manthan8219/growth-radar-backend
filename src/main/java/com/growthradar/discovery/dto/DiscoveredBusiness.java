package com.growthradar.discovery.dto;

public record DiscoveredBusiness(
        String externalId,
        String name,
        String category,
        String phone,
        String email,
        String websiteUrl,
        String address,
        String city,
        String state,
        String country,
        String postalCode,
        Double latitude,
        Double longitude,
        Double googleRating,
        Integer reviewCount,
        String sourceProvider
) {}
