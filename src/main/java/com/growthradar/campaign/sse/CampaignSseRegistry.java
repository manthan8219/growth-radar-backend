package com.growthradar.campaign.sse;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Manages active {@link SseEmitter}s keyed by campaign ID.
 *
 * <p>Production considerations addressed here:
 * <ul>
 *   <li><b>Heartbeat:</b> sends SSE comments every 25 s so proxies (nginx, ALB)
 *       don't silently drop idle connections at their 60 s timeout.</li>
 *   <li><b>Emitter cap:</b> max {@value #MAX_EMITTERS_PER_CAMPAIGN} connections per
 *       campaign to prevent unbounded memory growth from tab spam.</li>
 *   <li><b>Auto-prune:</b> dead emitters (network drop, closed tab) removed on next
 *       heartbeat or failed send.</li>
 * </ul>
 */
@Slf4j
@Component
public class CampaignSseRegistry {

    static final int MAX_EMITTERS_PER_CAMPAIGN = 20;

    private final Map<UUID, CopyOnWriteArrayList<SseEmitter>> emitters = new ConcurrentHashMap<>();

    // ── Registration ─────────────────────────────────────────────────────────

    /**
     * Creates and registers a new {@link SseEmitter} for the given campaign.
     * Returns {@code null} if the emitter cap is reached — caller should reject the request.
     */
    public SseEmitter register(UUID campaignId) {
        CopyOnWriteArrayList<SseEmitter> list =
                emitters.computeIfAbsent(campaignId, k -> new CopyOnWriteArrayList<>());

        if (list.size() >= MAX_EMITTERS_PER_CAMPAIGN) {
            log.warn("[SSE] Emitter cap reached for campaign {} ({} active)", campaignId, list.size());
            return null;
        }

        SseEmitter emitter = new SseEmitter(Long.MAX_VALUE); // heartbeat keeps proxies alive; container won't timeout
        list.add(emitter);

        Runnable remove = () -> removeOne(campaignId, emitter);
        emitter.onCompletion(remove);
        emitter.onTimeout(remove);
        emitter.onError(ex -> removeOne(campaignId, emitter));

        log.debug("[SSE] Registered emitter for campaign {} ({} active)", campaignId, list.size());
        return emitter;
    }

    // ── Send / complete ───────────────────────────────────────────────────────

    /**
     * Pushes a progress snapshot to all clients subscribed to this campaign.
     * Dead emitters are pruned on the spot.
     */
    public void send(UUID campaignId, CampaignProgressDto dto) {
        List<SseEmitter> list = emitters.get(campaignId);
        if (list == null || list.isEmpty()) return;
        pruneDeadAndSend(campaignId, list, emitter ->
                emitter.send(SseEmitter.event()
                        .name("progress")
                        .data(dto, MediaType.APPLICATION_JSON)));
    }

    /**
     * Completes all emitters for a campaign and removes them from the registry.
     * Call when the campaign reaches a terminal state.
     */
    public void completeAll(UUID campaignId) {
        List<SseEmitter> list = emitters.remove(campaignId);
        if (list == null) return;
        for (SseEmitter emitter : list) {
            try { emitter.complete(); } catch (Exception ignored) {}
        }
        log.debug("[SSE] Closed all emitters for terminal campaign {}", campaignId);
    }

    // ── Heartbeat ─────────────────────────────────────────────────────────────

    /**
     * Sends an SSE comment to every active emitter every 25 seconds.
     * Proxies (nginx default 60 s, ALB 60 s) will not drop connections that have
     * recent traffic, so this keeps all connections alive.
     */
    @Scheduled(fixedDelay = 25_000)
    public void heartbeat() {
        if (emitters.isEmpty()) return;
        emitters.forEach((campaignId, list) ->
                pruneDeadAndSend(campaignId, list, emitter ->
                        emitter.send(SseEmitter.event().comment("keepalive"))));
    }

    // ── Internal ─────────────────────────────────────────────────────────────

    private void pruneDeadAndSend(UUID campaignId,
                                  List<SseEmitter> list,
                                  EmitterAction action) {
        List<SseEmitter> dead = new ArrayList<>();
        for (SseEmitter emitter : list) {
            try {
                action.execute(emitter);
            } catch (Exception e) {
                log.debug("[SSE] Dead emitter pruned for campaign {}: {}", campaignId, e.getMessage());
                dead.add(emitter);
            }
        }
        list.removeAll(dead);
    }

    private void removeOne(UUID campaignId, SseEmitter emitter) {
        List<SseEmitter> list = emitters.get(campaignId);
        if (list != null) list.remove(emitter);
    }

    @FunctionalInterface
    private interface EmitterAction {
        void execute(SseEmitter emitter) throws Exception;
    }
}
