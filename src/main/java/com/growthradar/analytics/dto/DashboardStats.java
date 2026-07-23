package com.growthradar.analytics.dto;

public record DashboardStats(
        long totalCampaigns,
        long activeCampaigns,
        long totalBusinessesDiscovered,
        long totalAudited,
        long totalScored,
        long hotLeads,
        long warmLeads,
        long coldLeads,
        long totalOutreachSent,
        long totalConverted
) {}
