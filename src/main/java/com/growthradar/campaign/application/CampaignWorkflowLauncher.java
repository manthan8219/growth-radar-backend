package com.growthradar.campaign.application;

import java.util.UUID;

/**
 * Port (interface) for launching the campaign workflow engine.
 *
 * <p>The campaign module depends on this interface, not on any specific workflow
 * technology. The concrete implementation lives in the {@code workflow} module,
 * decoupling the campaign domain from Temporal.
 *
 * <p>When Temporal is ready, {@link TemporalCampaignWorkflowLauncher} becomes the
 * active Spring bean. For local development, it can be swapped for a no-op stub
 * without touching any campaign code.
 */
public interface CampaignWorkflowLauncher {

    /**
     * Launches the full campaign workflow asynchronously.
     *
     * <p>The implementation is expected to start the workflow and return immediately.
     * The caller must not block on workflow completion.
     *
     * @param campaignId the ID of the campaign whose workflow should be started
     */
    void startCampaignWorkflow(UUID campaignId);
}
