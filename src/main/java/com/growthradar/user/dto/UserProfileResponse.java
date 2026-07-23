package com.growthradar.user.dto;

import java.time.Instant;
import java.util.UUID;

public record UserProfileResponse(
        UUID id,
        String name,
        String email,
        String company,
        String phone,
        Instant createdAt
) {}
