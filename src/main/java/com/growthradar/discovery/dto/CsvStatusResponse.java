package com.growthradar.discovery.dto;

public record CsvStatusResponse(
        boolean exists,
        String filename,
        long sizeBytes
) {}
