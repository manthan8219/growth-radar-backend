package com.growthradar.campaign.controller;

import com.growthradar.campaign.application.CampaignService;
import com.growthradar.campaign.dto.CampaignResponse;
import com.growthradar.campaign.dto.CampaignSummaryResponse;
import com.growthradar.campaign.dto.CreateCampaignRequest;
import com.growthradar.campaign.dto.UpdateCampaignRequest;
import com.growthradar.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for Campaign lifecycle management.
 *
 * <p><strong>Responsibilities (only):</strong>
 * <ol>
 *   <li>Accept and structurally validate the HTTP request ({@code @Valid})</li>
 *   <li>Delegate to {@link CampaignService}</li>
 *   <li>Wrap the result in {@link ApiResponse} and return the appropriate HTTP status</li>
 * </ol>
 *
 * <p><strong>No business logic lives here.</strong>
 */
@RestController
@RequestMapping("/api/v1/campaigns")
@Tag(name = "Campaigns", description = "Campaign lifecycle management")
public class CampaignController {

    private final CampaignService campaignService;

    public CampaignController(CampaignService campaignService) {
        this.campaignService = campaignService;
    }

    // ── CRUD ──────────────────────────────────────────────────────

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new campaign in DRAFT state")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Campaign created"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed")
    })
    public ApiResponse<CampaignResponse> create(@Valid @RequestBody CreateCampaignRequest request) {
        return ApiResponse.success("Campaign created", campaignService.create(request));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a single campaign by ID")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Found"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Not found")
    })
    public ApiResponse<CampaignResponse> get(@PathVariable UUID id) {
        return ApiResponse.success(campaignService.get(id));
    }

    @GetMapping
    @Operation(summary = "List all campaigns (lightweight summaries)")
    public ApiResponse<List<CampaignSummaryResponse>> getAll() {
        return ApiResponse.success(campaignService.getAllSummaries());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Partially update a DRAFT campaign")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Updated"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Not found"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Campaign not in DRAFT state")
    })
    public ApiResponse<CampaignResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCampaignRequest request) {
        return ApiResponse.success("Campaign updated", campaignService.update(id, request));
    }

    // ── State transitions ──────────────────────────────────────────

    @PostMapping("/{id}/start")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Start a campaign (DRAFT → RUNNING)")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "204", description = "Campaign started"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Invalid state")
    })
    public void start(@PathVariable UUID id) {
        campaignService.start(id);
    }

    @PostMapping("/{id}/pause")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Pause a running campaign (RUNNING → PAUSED)")
    public void pause(@PathVariable UUID id) {
        campaignService.pause(id);
    }

    @PostMapping("/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Cancel a campaign (DRAFT/RUNNING/PAUSED → CANCELLED)")
    public void cancel(@PathVariable UUID id) {
        campaignService.cancel(id);
    }
}
