package com.growthradar.business.service;

import com.growthradar.audit.AuditResult;
import com.growthradar.audit.AuditService;
import com.growthradar.audit.WebsiteSignals;
import com.growthradar.business.dto.BusinessResponse;
import com.growthradar.business.dto.BusinessSummary;
import com.growthradar.business.entity.Business;
import com.growthradar.business.enums.BusinessStatus;
import com.growthradar.business.exception.BusinessNotFoundException;
import com.growthradar.business.mapper.BusinessMapper;
import com.growthradar.business.repository.BusinessRepository;
import com.growthradar.campaign.event.CampaignProgressEvent;
import com.growthradar.campaign.repository.CampaignRepository;
import com.growthradar.common.util.PageRequestBuilder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Slf4j
@Service
@Transactional(readOnly = true)
public class BusinessServiceImpl implements BusinessService {

    private final BusinessRepository     repository;
    private final BusinessMapper         mapper;
    private final AuditService           auditService;
    private final CampaignRepository     campaignRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final Executor               sseExecutor;

    public BusinessServiceImpl(
            BusinessRepository repository,
            BusinessMapper mapper,
            AuditService auditService,
            CampaignRepository campaignRepository,
            ApplicationEventPublisher eventPublisher,
            @Qualifier("sseExecutor") Executor sseExecutor) {
        this.repository       = repository;
        this.mapper           = mapper;
        this.auditService     = auditService;
        this.campaignRepository = campaignRepository;
        this.eventPublisher   = eventPublisher;
        this.sseExecutor      = sseExecutor;
    }

    @Override
    public Page<BusinessSummary> findAll(UUID campaignId, BusinessStatus status, int page, int size) {
        var pageable = PageRequestBuilder.of(page, size, Sort.by("createdAt").descending());
        Page<Business> businesses;

        if (campaignId != null && status != null) {
            businesses = repository.findByCampaignIdAndStatus(campaignId, status, pageable);
        } else if (campaignId != null) {
            businesses = repository.findByCampaignId(campaignId, pageable);
        } else if (status != null) {
            businesses = repository.findByStatus(status, pageable);
        } else {
            businesses = repository.findAll(pageable);
        }

        return businesses.map(mapper::toSummary);
    }

    @Override
    public BusinessResponse findById(UUID id) {
        return mapper.toResponse(findOrThrow(id));
    }

    @Override
    @Transactional
    public BusinessResponse updateStatus(UUID id, BusinessStatus newStatus) {
        Business business = findOrThrow(id);
        log.info("Business {} status: {} -> {}", id, business.getStatus(), newStatus);
        business.setStatus(newStatus);
        return mapper.toResponse(repository.save(business));
    }

    @Override
    @Transactional
    public BusinessResponse audit(UUID id) {
        Business business = findOrThrow(id);

        if (business.getStatus() == BusinessStatus.AUDITING) {
            log.info("[AUDIT] Business {} already auditing — skipped", id);
            return mapper.toResponse(business);
        }

        business.setStatus(BusinessStatus.AUDITING);
        repository.save(business);

        AuditResult result = auditService.audit(business);

        // ── Core audit fields ─────────────────────────────────────────────────────
        business.setWebsiteStatus(result.websiteStatus());
        if (result.websiteTitle() != null) business.setWebsiteTitle(result.websiteTitle());
        if (result.emailFound()   != null) business.setEmail(result.emailFound());
        business.setAuditedAt(Instant.now());

        // ── Score + tier ──────────────────────────────────────────────────────────
        business.setOpportunityScore(result.opportunityScore());
        if (result.opportunityTier() != null) {
            try {
                business.setOpportunityTier(
                    com.growthradar.common.enums.OpportunityTier.valueOf(result.opportunityTier()));
            } catch (IllegalArgumentException ignored) {}
        }

        // ── LLM/heuristic summary ─────────────────────────────────────────────────
        business.setAuditSummary(result.summary());
        if (result.issues() != null && !result.issues().isEmpty()) {
            business.setAuditIssues(String.join(" | ", result.issues()));
        }

        // ── Website signals ───────────────────────────────────────────────────────
        WebsiteSignals signals = result.signals();
        if (signals != null) {
            business.setHttpsEnabled(signals.httpsEnabled());
            business.setHasMetaDesc(signals.hasMetaDesc());
            business.setHasH1(signals.hasH1());
            business.setHasPhoneOnSite(signals.hasPhoneOnSite());
            business.setHasContactForm(signals.hasContactForm());
            business.setHasAnalytics(signals.hasAnalytics());
            business.setSocialLinks(signals.socialPlatforms().isEmpty()
                    ? null : String.join(",", signals.socialPlatforms()));
            business.setCmsPlatform(signals.cmsPlatform());
        }

        business.setStatus(BusinessStatus.SCORED);
        Business saved = repository.save(business);

        campaignRepository.incrementAuditedCount(business.getCampaignId());
        eventPublisher.publishEvent(new com.growthradar.campaign.event.CampaignProgressEvent(business.getCampaignId()));

        log.info("[AUDIT] Business {} scored — status={}, score={}, tier={}",
                id, result.websiteStatus(), result.opportunityScore(), result.opportunityTier());
        return mapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public int auditAllByCampaign(UUID campaignId) {
        List<Business> toAudit = repository.findByCampaignIdAndStatusInAndWebsiteUrlIsNotNull(
                campaignId,
                List.of(BusinessStatus.DISCOVERED, BusinessStatus.AUDITED));

        log.info("[AUDIT] Bulk audit — campaign {} — {} businesses queued", campaignId, toAudit.size());

        for (Business b : toAudit) {
            UUID bizId = b.getId();
            CompletableFuture.runAsync(() -> {
                try { audit(bizId); }
                catch (Exception ex) {
                    log.error("[AUDIT] Bulk audit failed for business {}: {}", bizId, ex.getMessage());
                }
            }, sseExecutor);
        }

        return toAudit.size();
    }

    private Business findOrThrow(UUID id) {
        return repository.findById(id).orElseThrow(() -> new BusinessNotFoundException(id));
    }
}
