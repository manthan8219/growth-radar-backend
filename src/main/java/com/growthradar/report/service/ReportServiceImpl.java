package com.growthradar.report.service;

import com.growthradar.common.util.PageRequestBuilder;
import com.growthradar.report.dto.ReportResponse;
import com.growthradar.report.entity.Report;
import com.growthradar.report.enums.ReportFormat;
import com.growthradar.report.enums.ReportStatus;
import com.growthradar.report.exception.ReportNotFoundException;
import com.growthradar.report.repository.ReportRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

    private final ReportRepository repository;

    public ReportServiceImpl(ReportRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public ReportResponse requestGeneration(UUID businessId, UUID campaignId, UUID auditId, ReportFormat format) {
        log.info("Report generation requested for business {} format {}", businessId, format);
        Report report = new Report();
        report.setBusinessId(businessId);
        report.setCampaignId(campaignId);
        report.setAuditId(auditId);
        report.setFormat(format);
        report.setStatus(ReportStatus.PENDING);
        // TODO: dispatch async generation job (PDF via iText / HTML via Thymeleaf)
        return toResponse(repository.save(report));
    }

    @Override
    public Page<ReportResponse> findAll(UUID campaignId, int page, int size) {
        var pageable = PageRequestBuilder.of(page, size);
        Page<Report> reports = (campaignId != null)
                ? repository.findByCampaignId(campaignId, pageable)
                : repository.findAll(pageable);
        return reports.map(this::toResponse);
    }

    @Override
    public ReportResponse findById(UUID id) {
        return toResponse(repository.findById(id).orElseThrow(() -> new ReportNotFoundException(id)));
    }

    private ReportResponse toResponse(Report r) {
        return new ReportResponse(r.getId(), r.getBusinessId(), r.getCampaignId(), r.getAuditId(),
                r.getFormat(), r.getStatus(), r.getDownloadUrl(), r.getFileSizeBytes(),
                r.getGeneratedAt(), r.getExpiresAt(), r.getCreatedAt());
    }
}
