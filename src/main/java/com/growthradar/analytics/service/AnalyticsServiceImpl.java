package com.growthradar.analytics.service;

import com.growthradar.analytics.dto.CampaignAnalytics;
import com.growthradar.analytics.dto.DashboardStats;
import com.growthradar.campaign.exception.CampaignNotFoundException;
import com.growthradar.campaign.repository.CampaignRepository;
import com.growthradar.campaign.domain.CampaignStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@Transactional(readOnly = true)
public class AnalyticsServiceImpl implements AnalyticsService {

    private final CampaignRepository campaignRepository;

    public AnalyticsServiceImpl(CampaignRepository campaignRepository) {
        this.campaignRepository = campaignRepository;
    }

    @Override
    public DashboardStats getDashboard() {
        long total = campaignRepository.count();
        long active = campaignRepository.findByStatus(CampaignStatus.RUNNING).size();
        // TODO: add business / audit / outreach counts via dedicated repo queries
        return new DashboardStats(total, active, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L);
    }

    @Override
    public CampaignAnalytics getCampaignAnalytics(UUID campaignId) {
        var campaign = campaignRepository.findById(campaignId)
                .orElseThrow(() -> new CampaignNotFoundException(campaignId));
        // TODO: populate detailed breakdowns from business / audit / outreach repos
        return new CampaignAnalytics(campaign.getId(), campaign.getName(),
                campaign.getDiscoveredCount(), campaign.getAuditedCount(), campaign.getScoredCount(),
                0, 0, 0, 0, 0, 0, 0.0);
    }
}
