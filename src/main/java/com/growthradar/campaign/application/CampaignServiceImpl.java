package com.growthradar.campaign.application;

import com.growthradar.campaign.domain.Campaign;
import com.growthradar.campaign.domain.CampaignCriteria;
import com.growthradar.campaign.dto.CampaignResponse;
import com.growthradar.campaign.dto.CampaignSummaryResponse;
import com.growthradar.campaign.dto.CreateCampaignRequest;
import com.growthradar.campaign.dto.UpdateCampaignRequest;
import com.growthradar.campaign.enums.DiscoveryProvider;
import com.growthradar.campaign.event.CampaignCreatedEvent;
import com.growthradar.campaign.event.CampaignProgressEvent;
import com.growthradar.campaign.event.CampaignStartedEvent;
import com.growthradar.campaign.exception.CampaignNotFoundException;
import com.growthradar.campaign.mapper.CampaignMapper;
import com.growthradar.campaign.repository.CampaignRepository;
import com.growthradar.campaign.validator.CampaignValidator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Orchestrates Campaign use cases.
 *
 * <p><strong>Responsibilities:</strong>
 * <ul>
 *   <li>Validate input via {@link CampaignValidator}</li>
 *   <li>Load aggregates from {@link CampaignRepository}</li>
 *   <li>Invoke domain methods on {@link Campaign} — no business logic lives here</li>
 *   <li>Persist the mutated aggregate</li>
 *   <li>Publish domain events via {@link ApplicationEventPublisher}</li>
 *   <li>Trigger the workflow via {@link CampaignWorkflowLauncher}</li>
 * </ul>
 *
 * <p><strong>What does NOT belong here:</strong>
 * State transition rules, invariant checks, counter logic — all of those
 * are in {@link Campaign}.
 */
@Slf4j
@Service
@Transactional(readOnly = true)
public class CampaignServiceImpl implements CampaignService {

    private final CampaignRepository       repository;
    private final CampaignMapper           mapper;
    private final CampaignValidator        validator;
    private final CampaignWorkflowLauncher workflowLauncher;
    private final ApplicationEventPublisher eventPublisher;

    public CampaignServiceImpl(
            CampaignRepository repository,
            CampaignMapper mapper,
            CampaignValidator validator,
            CampaignWorkflowLauncher workflowLauncher,
            ApplicationEventPublisher eventPublisher) {
        this.repository      = repository;
        this.mapper          = mapper;
        this.validator       = validator;
        this.workflowLauncher = workflowLauncher;
        this.eventPublisher  = eventPublisher;
    }

    // ── Use cases ─────────────────────────────────────────────────

    @Override
    @Transactional
    public CampaignResponse create(CreateCampaignRequest request) {
        validator.validateCreate(request);

        CampaignCriteria criteria = new CampaignCriteria(
            request.category(),
            request.location(),
            request.radiusKm(),
            request.maxResults(),
            request.searchQuery()
        );

        DiscoveryProvider provider = request.discoveryProvider() != null
            ? request.discoveryProvider()
            : DiscoveryProvider.GOOGLE_PLACES;

        Campaign campaign = Campaign.create(request.name(), request.description(), criteria, provider);
        campaign = repository.save(campaign);

        eventPublisher.publishEvent(new CampaignCreatedEvent(campaign.getId(), campaign.getCreatedAt()));
        log.info("Campaign created: id={}, name={}", campaign.getId(), campaign.getName());

        return mapper.toResponse(campaign);
    }

    @Override
    public CampaignResponse get(UUID campaignId) {
        return mapper.toResponse(findOrThrow(campaignId));
    }

    @Override
    public List<CampaignResponse> getAll() {
        return repository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))
            .stream()
            .map(mapper::toResponse)
            .toList();
    }

    @Override
    public List<CampaignSummaryResponse> getAllSummaries() {
        return repository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))
            .stream()
            .map(mapper::toSummary)
            .toList();
    }

    @Override
    @Transactional
    public void start(UUID campaignId) {
        Campaign campaign = findOrThrow(campaignId);

        // Domain entity enforces the state transition — throws if invalid
        campaign.start();
        campaign = repository.save(campaign);

        // Launch the workflow AFTER persisting so the campaign is visible to workers
        workflowLauncher.startCampaignWorkflow(campaignId);

        eventPublisher.publishEvent(new CampaignStartedEvent(campaignId, campaign.getStartedAt()));
        eventPublisher.publishEvent(new CampaignProgressEvent(campaignId));
        log.info("Campaign started: id={}", campaignId);
    }

    @Override
    @Transactional
    public void pause(UUID campaignId) {
        Campaign campaign = findOrThrow(campaignId);
        campaign.pause();
        repository.save(campaign);
        eventPublisher.publishEvent(new CampaignProgressEvent(campaignId));
        log.info("Campaign paused: id={}", campaignId);
    }

    @Override
    @Transactional
    public void cancel(UUID campaignId) {
        Campaign campaign = findOrThrow(campaignId);
        campaign.cancel();
        repository.save(campaign);
        eventPublisher.publishEvent(new CampaignProgressEvent(campaignId));
        log.info("Campaign cancelled: id={}", campaignId);
    }

    @Override
    @Transactional
    public CampaignResponse update(UUID campaignId, UpdateCampaignRequest request) {
        Campaign campaign = findOrThrow(campaignId);

        // Apply only the fields the caller supplied — null means "leave unchanged"
        if (request.name() != null) {
            campaign.updateName(request.name());
        }
        if (request.description() != null) {
            campaign.updateDescription(request.description());
        }

        // Criteria fields are updated together only when at least one is supplied
        if (request.category() != null || request.location() != null
                || request.radiusKm() != null || request.maxResults() != null
                || request.searchQuery() != null) {

            CampaignCriteria existing = campaign.getCriteria();
            CampaignCriteria updated  = new CampaignCriteria(
                request.category()     != null ? request.category()     : existing.getCategory(),
                request.location()     != null ? request.location()     : existing.getLocation(),
                request.radiusKm()     != null ? request.radiusKm()     : existing.getRadiusKm(),
                request.maxResults()   != null ? request.maxResults()   : existing.getMaxResults(),
                request.searchQuery()  != null ? request.searchQuery()  : existing.getSearchQuery()
            );
            campaign.updateCriteria(updated);
        }

        campaign = repository.save(campaign);
        log.info("Campaign updated: id={}", campaignId);
        return mapper.toResponse(campaign);
    }

    // ── Shared ────────────────────────────────────────────────────

    private Campaign findOrThrow(UUID id) {
        return repository.findById(id)
            .orElseThrow(() -> new CampaignNotFoundException(id));
    }
}
