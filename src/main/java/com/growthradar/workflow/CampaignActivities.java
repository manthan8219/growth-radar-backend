package com.growthradar.workflow;

import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

import java.util.UUID;

/**
 * Temporal activity interface for all campaign pipeline steps.
 *
 * Each activity corresponds to one phase of the campaign workflow:
 *   Discover → Audit → Score → Report → Outreach
 *
 * Activity implementations are thin orchestration wrappers that delegate
 * to the corresponding Spring service.
 */
@ActivityInterface
public interface CampaignActivities {

    @ActivityMethod
    int discoverBusinesses(UUID campaignId);

    @ActivityMethod
    int auditBusinesses(UUID campaignId);

    @ActivityMethod
    int scoreBusinesses(UUID campaignId);

    @ActivityMethod
    int generateReports(UUID campaignId);

    @ActivityMethod
    int queueOutreach(UUID campaignId);
}
