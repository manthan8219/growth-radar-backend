package com.growthradar.campaign.validator;

import com.growthradar.campaign.dto.CreateCampaignRequest;
import com.growthradar.common.exception.ValidationException;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Business-level validator for Campaign operations.
 *
 * <p>This layer catches semantic errors that {@code @Valid} bean-validation
 * cannot express — e.g. cross-field rules, business constraints, or checks
 * that require context beyond the request DTO.
 *
 * <p>Structural validation (blank strings, size limits) is handled by
 * {@code @NotBlank} / {@code @Size} on the DTOs. This validator handles the rest.
 */
@Component
public class CampaignValidator {

    /**
     * Validates a {@link CreateCampaignRequest} for business-rule compliance.
     *
     * @param request the incoming request
     * @throws ValidationException if any business rule is violated
     */
    public void validateCreate(CreateCampaignRequest request) {
        List<String> errors = new ArrayList<>();

        if (request.name() == null || request.name().isBlank()) {
            errors.add("Campaign name is required");
        }

        if (request.category() == null || request.category().isBlank()) {
            errors.add("Category is required (e.g. 'Dentist', 'Restaurant')");
        }

        if (request.location() == null || request.location().isBlank()) {
            errors.add("Location is required (e.g. 'Pune', 'Mumbai')");
        }

        if (request.radiusKm() != null && request.radiusKm() <= 0) {
            errors.add("Radius must be a positive integer");
        }

        if (request.radiusKm() != null && request.radiusKm() > 500) {
            errors.add("Radius cannot exceed 500 km");
        }

        if (request.maxResults() != null && request.maxResults() <= 0) {
            errors.add("Max results must be a positive integer");
        }

        if (request.maxResults() != null && request.maxResults() > 10_000) {
            errors.add("Max results cannot exceed 10,000");
        }

        if (!errors.isEmpty()) {
            throw new ValidationException("Campaign validation failed: " + String.join("; ", errors));
        }
    }
}
