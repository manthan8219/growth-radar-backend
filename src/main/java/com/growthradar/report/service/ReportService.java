package com.growthradar.report.service;

import com.growthradar.report.dto.ReportResponse;
import com.growthradar.report.enums.ReportFormat;
import org.springframework.data.domain.Page;

import java.util.UUID;

public interface ReportService {

    ReportResponse requestGeneration(UUID businessId, UUID campaignId, UUID auditId, ReportFormat format);

    Page<ReportResponse> findAll(UUID campaignId, int page, int size);

    ReportResponse findById(UUID id);
}
