package com.growthradar.user.dto;

import jakarta.validation.constraints.Size;

/**
 * Partial-update request for user profile. All fields are optional.
 * Only non-null fields are applied. Company and phone can be explicitly
 * set to empty string to clear them.
 */
public record UpdateProfileRequest(

        @Size(min = 2, max = 255, message = "Name must be between 2 and 255 characters")
        String name,

        @Size(max = 255)
        String company,

        @Size(max = 50)
        String phone

) {}
