package com.growthradar.outreach.controller;

import com.growthradar.common.dto.ApiResponse;
import com.growthradar.outreach.entity.Outreach;
import com.growthradar.outreach.service.OutreachService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/outreach")
@Tag(name = "Outreach", description = "Outreach pipeline management")
public class OutreachController {

    private final OutreachService outreachService;

    public OutreachController(OutreachService outreachService) {
        this.outreachService = outreachService;
    }

    @GetMapping
    @Operation(summary = "List outreach records")
    public ResponseEntity<ApiResponse<Page<Outreach>>> findAll(
            @RequestParam(required = false) UUID campaignId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(outreachService.findAll(campaignId, page, size)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get outreach by ID")
    public ResponseEntity<ApiResponse<Outreach>> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(outreachService.findById(id)));
    }
}
