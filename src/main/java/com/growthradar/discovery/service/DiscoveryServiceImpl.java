package com.growthradar.discovery.service;

import com.growthradar.business.entity.Business;
import com.growthradar.business.repository.BusinessRepository;
import com.growthradar.campaign.domain.Campaign;
import com.growthradar.campaign.repository.CampaignRepository;
import com.growthradar.discovery.dto.DiscoveredBusiness;
import com.growthradar.discovery.dto.DiscoveryRequest;
import com.growthradar.discovery.dto.DiscoveryResult;
import com.growthradar.campaign.event.CampaignProgressEvent;
import com.growthradar.discovery.provider.BusinessDiscoveryProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

/**
 * Orchestrates parallel discovery across all available {@link BusinessDiscoveryProvider}s.
 *
 * <h2>Flow</h2>
 * <ol>
 *   <li>Load campaign from DB — build a {@link DiscoveryRequest} from its criteria.</li>
 *   <li>Collect every {@code @Component} provider that passes {@link BusinessDiscoveryProvider#isAvailable()}.</li>
 *   <li>Run each provider concurrently on the {@code discoveryExecutor} thread pool.</li>
 *   <li>Merge results; deduplicate by {@code externalId} (first-seen wins).</li>
 *   <li>Persist merged results as {@link Business} entities.</li>
 *   <li>Atomically update {@code campaign.discoveredCount}.</li>
 * </ol>
 *
 * <h2>Error isolation</h2>
 * A failure in one provider is logged and skipped — other providers still contribute results.
 */
@Slf4j
@Service
public class DiscoveryServiceImpl implements DiscoveryService {

    private final List<BusinessDiscoveryProvider> providers;
    private final CampaignRepository              campaignRepository;
    private final BusinessRepository              businessRepository;
    private final Executor                        discoveryExecutor;
    private final ApplicationEventPublisher       eventPublisher;

    public DiscoveryServiceImpl(
            List<BusinessDiscoveryProvider> providers,
            CampaignRepository campaignRepository,
            BusinessRepository businessRepository,
            @Qualifier("discoveryExecutor") Executor discoveryExecutor,
            ApplicationEventPublisher eventPublisher) {
        this.providers          = providers;
        this.campaignRepository = campaignRepository;
        this.businessRepository = businessRepository;
        this.discoveryExecutor  = discoveryExecutor;
        this.eventPublisher     = eventPublisher;
    }

    // ── DiscoveryService ─────────────────────────────────────────────────────

    @Override
    @Transactional
    public DiscoveryResult discover(UUID campaignId) {
        Campaign campaign = campaignRepository.findById(campaignId)
                .orElseThrow(() -> new IllegalArgumentException("Campaign not found: " + campaignId));

        List<BusinessDiscoveryProvider> available = providers.stream()
                .filter(BusinessDiscoveryProvider::isAvailable)
                .toList();

        if (available.isEmpty()) {
            log.warn("[DISCOVERY] No providers available for campaign {}", campaignId);
            return new DiscoveryResult(campaignId, "NONE", 0, 0, List.of());
        }

        int maxResults = campaign.getCriteria().getMaxResults() != null
                ? campaign.getCriteria().getMaxResults()
                : 100;

        List<String> keywords = new ArrayList<>();
        keywords.add(campaign.getCriteria().getCategory());
        String searchQuery = campaign.getCriteria().getSearchQuery();
        if (searchQuery != null && !searchQuery.isBlank()) {
            keywords.add(searchQuery);
        }

        DiscoveryRequest request = new DiscoveryRequest(
                campaignId,
                keywords,
                List.of(campaign.getCriteria().getLocation()),
                campaign.getCriteria().getRadiusKm(),
                maxResults,
                "ALL"
        );

        log.info("[DISCOVERY] Campaign {} — running {} provider(s) in parallel: {}",
                campaignId,
                available.size(),
                available.stream().map(p -> p.providerType().name()).collect(Collectors.joining(", ")));

        // ── Run all providers concurrently ───────────────────────────────────
        List<CompletableFuture<List<DiscoveredBusiness>>> futures = available.stream()
                .map(provider -> CompletableFuture
                        .supplyAsync(() -> runProvider(provider, request), discoveryExecutor)
                        .exceptionally(ex -> {
                            log.error("[DISCOVERY] Provider {} failed for campaign {}: {}",
                                    provider.providerType(), campaignId, ex.getMessage(), ex);
                            return List.of();
                        }))
                .toList();

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        // ── Merge + deduplicate by externalId ────────────────────────────────
        Map<String, DiscoveredBusiness> deduped = new LinkedHashMap<>();
        for (CompletableFuture<List<DiscoveredBusiness>> future : futures) {
            for (DiscoveredBusiness b : future.join()) {
                deduped.putIfAbsent(b.externalId(), b);
            }
        }

        List<DiscoveredBusiness> merged = new ArrayList<>(deduped.values());
        log.info("[DISCOVERY] Campaign {} — {} unique businesses discovered (before DB save)",
                campaignId, merged.size());

        // ── Persist as Business entities ─────────────────────────────────────
        List<Business> entities = merged.stream()
                .map(d -> toEntity(d, campaignId))
                .toList();

        businessRepository.saveAll(entities);

        // ── Update campaign discovered count (atomic DB increment) ────────────
        if (!merged.isEmpty()) {
            campaignRepository.addDiscoveredCount(campaignId, merged.size());
            // Notify SSE clients — fires after this transaction commits
            eventPublisher.publishEvent(new CampaignProgressEvent(campaignId));
        }

        log.info("[DISCOVERY] Campaign {} — discovery complete, {} businesses saved",
                campaignId, merged.size());

        return new DiscoveryResult(campaignId, "MERGED", maxResults, merged.size(), merged);
    }

    @Override
    public List<String> availableProviders() {
        return providers.stream()
                .filter(BusinessDiscoveryProvider::isAvailable)
                .map(p -> p.providerType().name())
                .toList();
    }

    // ── Private helpers ──────────────────────────────────────────────────────

    private List<DiscoveredBusiness> runProvider(BusinessDiscoveryProvider provider,
                                                  DiscoveryRequest request) {
        log.info("[DISCOVERY] Provider {} starting for campaign {}",
                provider.providerType(), request.campaignId());
        long start = System.currentTimeMillis();
        List<DiscoveredBusiness> results = provider.discover(request);
        log.info("[DISCOVERY] Provider {} finished in {}ms — {} results",
                provider.providerType(), System.currentTimeMillis() - start, results.size());
        return results;
    }

    private Business toEntity(DiscoveredBusiness d, UUID campaignId) {
        Business b = new Business();
        b.setCampaignId(campaignId);
        b.setExternalId(d.externalId());
        b.setName(d.name());
        b.setCategory(d.category());
        b.setPhone(d.phone());
        b.setEmail(d.email());
        b.setWebsiteUrl(d.websiteUrl());
        b.setAddress(d.address());
        b.setCity(d.city());
        b.setState(d.state());
        b.setCountry(d.country());
        b.setPostalCode(d.postalCode());
        b.setLatitude(d.latitude());
        b.setLongitude(d.longitude());
        b.setGoogleRating(d.googleRating());
        b.setReviewCount(d.reviewCount());
        b.setSourceProvider(d.sourceProvider());
        return b;
    }
}
