package com.growthradar.workflow;

import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

import java.util.UUID;

/**
 * Temporal workflow interface for the full campaign pipeline.
 *
 * The workflow orchestrates the five phases in sequence:
 *   1. Discovery  — find businesses matching campaign criteria
 *   2. Audit      — analyse each business website (via Node.js service)
 *   3. Scoring    — calculate opportunity score per business
 *   4. Reporting  — generate PDF/HTML reports for qualified leads
 *   5. Outreach   — enqueue messages for hot/warm leads
 */
@WorkflowInterface
public interface CampaignWorkflow {

    @WorkflowMethod
    void execute(UUID campaignId);
}
