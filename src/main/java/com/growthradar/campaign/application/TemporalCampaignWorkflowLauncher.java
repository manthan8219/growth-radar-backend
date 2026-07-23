package com.growthradar.campaign.application;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Placeholder implementation of {@link CampaignWorkflowLauncher}.
 *
 * <p>This class exists to satisfy the dependency inversion principle: the campaign
 * module only knows the interface, not the Temporal SDK. When the workflow module
 * is fully implemented, this class will be replaced with the real Temporal stub
 * invocation — the campaign module requires zero changes.
 *
 * <p><strong>TODO:</strong> Replace body of {@link #startCampaignWorkflow} with:
 * <pre>
 *   WorkflowOptions options = WorkflowOptions.newBuilder()
 *       .setTaskQueue(Constants.CAMPAIGN_TASK_QUEUE)
 *       .setWorkflowId(Constants.CAMPAIGN_WORKFLOW_ID_PREFIX + campaignId)
 *       .build();
 *   CampaignWorkflow workflow = workflowClient.newWorkflowStub(CampaignWorkflow.class, options);
 *   WorkflowClient.start(workflow::execute, campaignId);
 * </pre>
 */
@Slf4j
@Component
public class TemporalCampaignWorkflowLauncher implements CampaignWorkflowLauncher {

    @Override
    public void startCampaignWorkflow(UUID campaignId) {
        // Temporal integration not yet wired — workflow module to be implemented.
        log.info("[PLACEHOLDER] Campaign workflow would be started for campaignId={}", campaignId);
    }
}
