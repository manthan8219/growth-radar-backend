package com.growthradar.user.dto;

public record AuthResponse(
        String token,
        String tokenType,
        long expiresIn,
        UserProfileResponse user
) {}
