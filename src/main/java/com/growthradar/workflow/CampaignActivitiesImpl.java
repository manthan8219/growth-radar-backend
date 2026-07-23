package com.growthradar.workflow;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Temporal activity implementations — all pipeline phases are stubbed.
 *
 * Each method will eventually delegate to the corresponding Spring service:
 *   - discoverBusinesses  → DiscoveryService
 *   - auditBusinesses     → AuditService (enqueues to Node.js analysis service)
 *   - scoreBusinesses     → ScoringService
 *   - generateReports     → ReportService
 *   - queueOutreach       → OutreachService
 */
@Slf4j
@Component
public class CampaignActivitiesImpl implements CampaignActivities {

    @Override
    public int discoverBusinesses(UUID campaignId) {
        log.info("[Activity] discoverBusinesses — campaignId={} — not yet implemented", campaignId);
        // TODO: call DiscoveryService.discover(campaignId)
        return 0;
    }

    @Override
    public int auditBusinesses(UUID campaignId) {
        log.info("[Activity] auditBusinesses — campaignId={} — not yet implemented", campaignId);
        // TODO: fetch DISCOVERED businesses, enqueue each to Node.js analysis service
        return 0;
    }

    @Override
    public int scoreBusinesses(UUID campaignId) {
        log.info("[Activity] scoreBusinesses — campaignId={} — not yet implemented", campaignId);
        // TODO: fetch AUDITED businesses, call ScoringService.score(businessId) for each
        return 0;
    }

    @Override
    public int generateReports(UUID campaignId) {
        log.info("[Activity] generateReports — campaignId={} — not yet implemented", campaignId);
        // TODO: fetch HOT/WARM businesses, call ReportService.requestGeneration for each
        return 0;
    }

    @Override
    public int queueOutreach(UUID campaignId) {
        log.info("[Activity] queueOutreach — campaignId={} — not yet implemented", campaignId);
        // TODO: fetch scored businesses above threshold, call OutreachService.queue
        return 0;
    }
}
