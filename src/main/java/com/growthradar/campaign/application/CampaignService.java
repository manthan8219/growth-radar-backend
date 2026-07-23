package com.growthradar.campaign.application;

import com.growthradar.campaign.dto.CampaignResponse;
import com.growthradar.campaign.dto.CampaignSummaryResponse;
import com.growthradar.campaign.dto.CreateCampaignRequest;
import com.growthradar.campaign.dto.UpdateCampaignRequest;

import java.util.List;
import java.util.UUID;

/**
 * Application service interface for Campaign use cases.
 *
 * <p>Defines the operations available to the controller and other application-layer
 * components. Business rules and state transitions are NOT implemented here —
 * they belong to the {@link com.growthradar.campaign.domain.Campaign} aggregate.
 *
 * <p>This interface is the boundary between the HTTP layer and the domain.
 */
public interface CampaignService {

    /**
     * Creates a new Campaign in DRAFT state.
     *
     * @param request validated creation request
     * @return full representation of the created campaign
     */
    CampaignResponse create(CreateCampaignRequest request);

    /**
     * Retrieves a single Campaign by its ID.
     *
     * @param campaignId the campaign UUID
     * @return full campaign representation
     * @throws com.growthradar.campaign.exception.CampaignNotFoundException if not found
     */
    CampaignResponse get(UUID campaignId);

    /**
     * Returns all campaigns ordered by creation date descending.
     *
     * @return list of full campaign representations
     */
    List<CampaignResponse> getAll();

    /**
     * Returns all campaigns as lightweight summaries for list views.
     *
     * @return list of summary representations
     */
    List<CampaignSummaryResponse> getAllSummaries();

    /**
     * Starts the campaign workflow. Transitions the campaign from DRAFT (or PAUSED) to RUNNING.
     *
     * @param campaignId the campaign UUID
     * @throws com.growthradar.campaign.exception.CampaignNotFoundException      if not found
     * @throws com.growthradar.campaign.exception.InvalidCampaignStateException  if not in a startable state
     */
    void start(UUID campaignId);

    /**
     * Pauses a RUNNING campaign.
     *
     * @param campaignId the campaign UUID
     * @throws com.growthradar.campaign.exception.InvalidCampaignStateException if not RUNNING
     */
    void pause(UUID campaignId);

    /**
     * Cancels a campaign. Valid from DRAFT, RUNNING, or PAUSED.
     *
     * @param campaignId the campaign UUID
     * @throws com.growthradar.campaign.exception.InvalidCampaignStateException if already terminal
     */
    void cancel(UUID campaignId);

    /**
     * Partially updates a DRAFT campaign. Only non-null fields in the request are applied.
     *
     * @param campaignId the campaign UUID
     * @param request    fields to update (all optional)
     * @return updated campaign representation
     * @throws com.growthradar.campaign.exception.CampaignNotFoundException     if not found
     * @throws com.growthradar.campaign.exception.InvalidCampaignStateException if not in DRAFT
     */
    CampaignResponse update(UUID campaignId, UpdateCampaignRequest request);
}
