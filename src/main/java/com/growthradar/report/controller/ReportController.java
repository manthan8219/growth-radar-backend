package com.growthradar.report.controller;

import com.growthradar.common.dto.ApiResponse;
import com.growthradar.report.dto.ReportResponse;
import com.growthradar.report.enums.ReportFormat;
import com.growthradar.report.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reports")
@Tag(name = "Reports", description = "Audit report generation")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @PostMapping
    @Operation(summary = "Request report generation")
    public ResponseEntity<ApiResponse<ReportResponse>> requestGeneration(
            @RequestParam UUID businessId,
            @RequestParam UUID campaignId,
            @RequestParam(required = false) UUID auditId,
            @RequestParam(defaultValue = "PDF") ReportFormat format) {
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(ApiResponse.success("Report queued",
                        reportService.requestGeneration(businessId, campaignId, auditId, format)));
    }

    @GetMapping
    @Operation(summary = "List reports")
    public ResponseEntity<ApiResponse<Page<ReportResponse>>> findAll(
            @RequestParam(required = false) UUID campaignId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(reportService.findAll(campaignId, page, size)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get report by ID")
    public ResponseEntity<ApiResponse<ReportResponse>> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(reportService.findById(id)));
    }
}
