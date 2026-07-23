package com.growthradar.campaign.sse;

import com.growthradar.campaign.domain.CampaignStatus;
import com.growthradar.campaign.event.CampaignProgressEvent;
import com.growthradar.campaign.repository.CampaignRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Set;

/**
 * Listens for {@link CampaignProgressEvent}s published after a transaction commits,
 * loads the fresh campaign state from DB, and pushes it to all subscribed SSE clients.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CampaignSseEventListener {

    private static final Set<CampaignStatus> TERMINAL = Set.of(
            CampaignStatus.COMPLETED,
            CampaignStatus.FAILED,
            CampaignStatus.CANCELLED
    );

    private final CampaignSseRegistry registry;
    private final CampaignRepository  campaignRepository;

    /**
     * Fires after the publishing transaction commits — guarantees the DB row
     * already reflects the new state when we load it here.
     *
     * <p>Runs on the {@code discoveryExecutor} so it never blocks the calling thread.
     */
    @Async("sseExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCampaignProgress(CampaignProgressEvent event) {
        campaignRepository.findById(event.campaignId()).ifPresent(campaign -> {
            CampaignProgressDto dto = CampaignSseController.toDto(campaign);
            registry.send(event.campaignId(), dto);
            log.debug("[SSE] Pushed progress for campaign {}: status={}, discovered={}",
                    event.campaignId(), dto.status(), dto.discoveredCount());

            if (TERMINAL.contains(campaign.getStatus())) {
                registry.completeAll(event.campaignId());
            }
        });
    }
}
