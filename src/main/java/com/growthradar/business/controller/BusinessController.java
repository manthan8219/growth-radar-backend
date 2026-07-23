package com.growthradar.business.controller;

import com.growthradar.business.dto.BusinessResponse;
import com.growthradar.business.dto.BusinessSummary;
import com.growthradar.business.enums.BusinessStatus;
import com.growthradar.business.service.BusinessService;
import com.growthradar.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/businesses")
@Tag(name = "Businesses", description = "Discovered business management")
public class BusinessController {

    private final BusinessService businessService;

    public BusinessController(BusinessService businessService) {
        this.businessService = businessService;
    }

    @GetMapping
    @Operation(summary = "List businesses")
    public ResponseEntity<ApiResponse<Page<BusinessSummary>>> findAll(
            @RequestParam(required = false) UUID campaignId,
            @RequestParam(required = false) BusinessStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                businessService.findAll(campaignId, status, page, size)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get business by ID")
    public ResponseEntity<ApiResponse<BusinessResponse>> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(businessService.findById(id)));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Update business status")
    public ResponseEntity<ApiResponse<BusinessResponse>> updateStatus(
            @PathVariable UUID id,
            @RequestParam BusinessStatus status) {
        return ResponseEntity.ok(ApiResponse.success(businessService.updateStatus(id, status)));
    }

    @PostMapping("/{id}/audit")
    @Operation(summary = "Audit business website — probe URL, extract title and email")
    public ResponseEntity<ApiResponse<BusinessResponse>> audit(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(businessService.audit(id)));
    }

    @PostMapping("/campaign/{campaignId}/audit-all")
    @Operation(summary = "Audit all discovered businesses in a campaign")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> auditAll(
            @PathVariable UUID campaignId) {
        int submitted = businessService.auditAllByCampaign(campaignId);
        return ResponseEntity.accepted()
                .body(ApiResponse.success(Map.of("submitted", submitted)));
    }
}
