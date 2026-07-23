package com.growthradar.analytics.controller;

import com.growthradar.analytics.dto.CampaignAnalytics;
import com.growthradar.analytics.dto.DashboardStats;
import com.growthradar.analytics.service.AnalyticsService;
import com.growthradar.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/analytics")
@Tag(name = "Analytics", description = "Platform analytics and metrics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping
    @Operation(summary = "Platform dashboard stats")
    public ResponseEntity<ApiResponse<DashboardStats>> dashboard() {
        return ResponseEntity.ok(ApiResponse.success(analyticsService.getDashboard()));
    }

    @GetMapping("/campaigns/{campaignId}")
    @Operation(summary = "Analytics for a specific campaign")
    public ResponseEntity<ApiResponse<CampaignAnalytics>> campaign(@PathVariable UUID campaignId) {
        return ResponseEntity.ok(ApiResponse.success(analyticsService.getCampaignAnalytics(campaignId)));
    }
}
