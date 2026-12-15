package com.pigit.notification.schedule;

import com.pigit.notification.application.SseHub;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Keeps SSE connections alive and prunes dead emitters.
 */
@Component
public class SseHeartbeatJob {

    private final SseHub sseHub;

    public SseHeartbeatJob(SseHub sseHub) {
        this.sseHub = sseHub;
    }

    @Scheduled(fixedRate = 25_000)
    public void heartbeat() {
        if (sseHub.connectionCount() > 0) {
            sseHub.heartbeat();
        }
    }
}
