package com.growthradar.discovery.controller;

import com.growthradar.common.dto.ApiResponse;
import com.growthradar.common.exception.ValidationException;
import com.growthradar.configuration.properties.AppProperties;
import com.growthradar.discovery.dto.CsvStatusResponse;
import com.growthradar.discovery.dto.DiscoveryResult;
import com.growthradar.discovery.service.DiscoveryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/discovery")
@Tag(name = "Discovery", description = "Business discovery operations")
public class DiscoveryController {

    private final DiscoveryService discoveryService;
    private final Path csvBasePath;

    public DiscoveryController(DiscoveryService discoveryService, AppProperties appProperties) {
        this.discoveryService = discoveryService;
        this.csvBasePath = Paths.get(appProperties.discovery().csv().basePath());
    }

    @PostMapping("/campaigns/{campaignId}")
    @Operation(summary = "Trigger discovery for a campaign")
    public ResponseEntity<ApiResponse<DiscoveryResult>> discover(@PathVariable UUID campaignId) {
        return ResponseEntity.ok(ApiResponse.success(discoveryService.discover(campaignId)));
    }

    @GetMapping("/providers")
    @Operation(summary = "List available discovery providers")
    public ResponseEntity<ApiResponse<List<String>>> providers() {
        return ResponseEntity.ok(ApiResponse.success(discoveryService.availableProviders()));
    }

    // ── CSV upload ────────────────────────────────────────────────────────────

    @PostMapping("/campaigns/{campaignId}/csv")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Upload a CSV file to seed businesses for a campaign")
    public ApiResponse<CsvStatusResponse> uploadCsv(
            @PathVariable UUID campaignId,
            @RequestParam("file") MultipartFile file) throws IOException {

        if (file.isEmpty()) {
            throw new ValidationException("CSV_EMPTY", "Uploaded file is empty");
        }

        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase().endsWith(".csv")) {
            throw new ValidationException("CSV_INVALID_TYPE", "Only .csv files are accepted");
        }

        Files.createDirectories(csvBasePath);
        Path dest = csvBasePath.resolve(campaignId + ".csv");
        Files.copy(file.getInputStream(), dest, StandardCopyOption.REPLACE_EXISTING);

        return ApiResponse.success(new CsvStatusResponse(true, campaignId + ".csv", Files.size(dest)));
    }

    @GetMapping("/campaigns/{campaignId}/csv/status")
    @Operation(summary = "Check whether a CSV file has been uploaded for a campaign")
    public ApiResponse<CsvStatusResponse> csvStatus(@PathVariable UUID campaignId) throws IOException {
        Path file = csvBasePath.resolve(campaignId + ".csv");
        if (Files.exists(file)) {
            return ApiResponse.success(new CsvStatusResponse(true, campaignId + ".csv", Files.size(file)));
        }
        return ApiResponse.success(new CsvStatusResponse(false, null, 0));
    }

    @DeleteMapping("/campaigns/{campaignId}/csv")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete the CSV file for a campaign")
    public void deleteCsv(@PathVariable UUID campaignId) throws IOException {
        Path file = csvBasePath.resolve(campaignId + ".csv");
        Files.deleteIfExists(file);
    }
}
