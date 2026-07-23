package com.growthradar.workflow;

import com.growthradar.common.constants.Constants;
import io.temporal.activity.ActivityOptions;
import io.temporal.common.RetryOptions;
import io.temporal.workflow.Workflow;

import java.time.Duration;
import java.util.UUID;

/**
 * Temporal workflow implementation.
 * Orchestrates all five pipeline phases sequentially.
 * Activity logic is not yet implemented — see CampaignActivitiesImpl.
 */
public class CampaignWorkflowImpl implements CampaignWorkflow {

    private static final ActivityOptions ACTIVITY_OPTIONS = ActivityOptions.newBuilder()
            .setStartToCloseTimeout(Duration.ofMinutes(10))
            .setRetryOptions(RetryOptions.newBuilder()
                    .setMaximumAttempts(3)
                    .setInitialInterval(Duration.ofSeconds(5))
                    .setBackoffCoefficient(2.0)
                    .build())
            .build();

    private final CampaignActivities activities =
            Workflow.newActivityStub(CampaignActivities.class, ACTIVITY_OPTIONS);

    @Override
    public void execute(UUID campaignId) {
        Workflow.getLogger(CampaignWorkflowImpl.class)
                .info("Campaign workflow started: {}", campaignId);

        activities.discoverBusinesses(campaignId);
        activities.auditBusinesses(campaignId);
        activities.scoreBusinesses(campaignId);
        activities.generateReports(campaignId);
        activities.queueOutreach(campaignId);

        Workflow.getLogger(CampaignWorkflowImpl.class)
                .info("Campaign workflow completed: {}", campaignId);
    }
}
