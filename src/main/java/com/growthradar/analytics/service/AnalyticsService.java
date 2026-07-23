package com.growthradar.analytics.service;

import com.growthradar.analytics.dto.CampaignAnalytics;
import com.growthradar.analytics.dto.DashboardStats;

import java.util.UUID;

public interface AnalyticsService {

    DashboardStats getDashboard();

    CampaignAnalytics getCampaignAnalytics(UUID campaignId);
}
