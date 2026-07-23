package com.growthradar.campaign.dto;

import com.growthradar.campaign.enums.DiscoveryProvider;
import jakarta.validation.constraints.*;

/**
 * Request DTO for creating a new Campaign.
 *
 * <p>Structural validation is handled by {@code @Valid} in the controller.
 * Business-level validation is handled by {@link com.growthradar.campaign.validator.CampaignValidator}.
 *
 * <p>Example request body:
 * <pre>{@code
 * {
 *   "name": "Pune Dentist Discovery",
 *   "category": "Dentist",
 *   "location": "Pune",
 *   "radiusKm": 20,
 *   "maxResults": 500
 * }
 * }</pre>
 */
public record CreateCampaignRequest(

        @NotBlank(message = "Campaign name is required")
        @Size(min = 2, max = 255, message = "Name must be 2–255 characters")
        String name,

        @Size(max = 500, message = "Description must not exceed 500 characters")
        String description,

        @NotBlank(message = "Category is required")
        @Size(max = 100, message = "Category must not exceed 100 characters")
        String category,

        @NotBlank(message = "Location is required")
        @Size(max = 255, message = "Location must not exceed 255 characters")
        String location,

        @Positive(message = "Radius must be positive")
        @Max(value = 500, message = "Radius cannot exceed 500 km")
        Integer radiusKm,

        @Positive(message = "Max results must be positive")
        @Max(value = 10_000, message = "Max results cannot exceed 10,000")
        Integer maxResults,

        /** Defaults to {@code MOCK} in the service layer if not provided. */
        DiscoveryProvider discoveryProvider,

        /**
         * Optional keyword to narrow the search within the category.
         * e.g. category="IT Services", searchQuery="React developers"
         */
        @Size(max = 255, message = "Search query must not exceed 255 characters")
        String searchQuery
) {}
