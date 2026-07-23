package com.growthradar.discovery.event;

import com.growthradar.campaign.event.CampaignStartedEvent;
import com.growthradar.discovery.service.DiscoveryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Listens for {@link CampaignStartedEvent} and kicks off parallel discovery.
 *
 * <p>{@code @TransactionalEventListener(AFTER_COMMIT)} guarantees the {@code start()}
 * transaction has committed before discovery begins — {@link DiscoveryService#discover}
 * will always read the campaign as RUNNING.
 * {@code @Async("discoveryExecutor")} ensures this never blocks the HTTP request thread.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CampaignDiscoveryEventListener {

    private final DiscoveryService discoveryService;

    @Async("discoveryExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCampaignStarted(CampaignStartedEvent event) {
        log.info("[DISCOVERY] CampaignStartedEvent received for campaign {} — launching discovery",
                event.campaignId());
        try {
            discoveryService.discover(event.campaignId());
        } catch (Exception e) {
            log.error("[DISCOVERY] Discovery failed for campaign {}: {}",
                    event.campaignId(), e.getMessage(), e);
        }
    }
}
