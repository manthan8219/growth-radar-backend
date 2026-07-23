package com.growthradar.campaign.sse;

import com.growthradar.campaign.domain.Campaign;
import com.growthradar.campaign.domain.CampaignStatus;
import com.growthradar.campaign.repository.CampaignRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;

/**
 * SSE endpoint — browser connects here and receives push updates as the campaign progresses.
 *
 * <p>Production edge cases handled:
 * <ul>
 *   <li><b>Terminal state on connect:</b> if the campaign is already COMPLETED / FAILED /
 *       CANCELLED, the current state is sent once and the connection is immediately closed.
 *       The emitter is never registered in the registry, so no memory is leaked.</li>
 *   <li><b>Emitter cap:</b> if {@link CampaignSseRegistry#MAX_EMITTERS_PER_CAMPAIGN} is
 *       reached, a 429-style SSE error event is returned and the emitter is completed.</li>
 * </ul>
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/campaigns")
@RequiredArgsConstructor
public class CampaignSseController {

    private static final Set<CampaignStatus> TERMINAL = Set.of(
            CampaignStatus.COMPLETED,
            CampaignStatus.FAILED,
            CampaignStatus.CANCELLED
    );

    private final CampaignSseRegistry registry;
    private final CampaignRepository  campaignRepository;

    /**
     * {@code GET /api/v1/campaigns/{id}/sse}
     *
     * <p>Sends the current campaign state immediately, then streams further {@code progress}
     * events as the campaign progresses. The server closes the stream when the campaign
     * reaches a terminal state.
     */
    @GetMapping(value = "/{id}/sse", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@PathVariable UUID id) {
        Campaign campaign = campaignRepository.findById(id).orElse(null);

        // Campaign not found — complete immediately
        if (campaign == null) {
            SseEmitter dead = new SseEmitter(1L);
            dead.complete();
            return dead;
        }

        CampaignProgressDto dto = toDto(campaign);

        // Terminal state: send snapshot and close — do NOT register in the registry.
        // This avoids a leak where completeAll() already ran and would never clean this up.
        if (TERMINAL.contains(campaign.getStatus())) {
            SseEmitter once = new SseEmitter(1L);
            try {
                once.send(SseEmitter.event().name("progress").data(dto, MediaType.APPLICATION_JSON));
            } catch (IOException ignored) {}
            once.complete();
            log.debug("[SSE] Terminal campaign {} — sent snapshot and closed", id);
            return once;
        }

        // Active campaign — register and keep the connection open
        SseEmitter emitter = registry.register(id);

        // Cap reached
        if (emitter == null) {
            SseEmitter rejected = new SseEmitter(1L);
            try {
                rejected.send(SseEmitter.event().name("error").data("Too many connections"));
            } catch (IOException ignored) {}
            rejected.complete();
            return rejected;
        }

        // Push current state immediately so the browser doesn't wait for the next event
        try {
            emitter.send(SseEmitter.event().name("progress").data(dto, MediaType.APPLICATION_JSON));
        } catch (IOException e) {
            log.debug("[SSE] Failed to send initial state for campaign {}: {}", id, e.getMessage());
            emitter.completeWithError(e);
        }

        log.debug("[SSE] Client subscribed to campaign {}", id);
        return emitter;
    }

    // ── Package-visible so CampaignSseEventListener can reuse ────────────────

    static CampaignProgressDto toDto(Campaign campaign) {
        return new CampaignProgressDto(
                campaign.getId(),
                campaign.getStatus().name(),
                campaign.getDiscoveredCount(),
                campaign.getAuditedCount(),
                campaign.getScoredCount()
        );
    }
}
