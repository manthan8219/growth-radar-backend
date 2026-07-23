package com.growthradar.report.dto;

import com.growthradar.report.enums.ReportFormat;
import com.growthradar.report.enums.ReportStatus;

import java.time.Instant;
import java.util.UUID;

public record ReportResponse(
        UUID id,
        UUID businessId,
        UUID campaignId,
        UUID auditId,
        ReportFormat format,
        ReportStatus status,
        String downloadUrl,
        Long fileSizeBytes,
        Instant generatedAt,
        Instant expiresAt,
        Instant createdAt
) {}
