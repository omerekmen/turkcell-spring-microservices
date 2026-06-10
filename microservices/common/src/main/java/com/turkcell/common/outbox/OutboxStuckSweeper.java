package com.turkcell.common.outbox;

import java.time.Duration;

import org.springframework.scheduling.annotation.Scheduled;

/**
 * Periodically asks the {@link OutboxReconciler} to flag outbox rows stuck in PENDING. Interval is
 * {@code turkcell.outbox.reconciler.sweep-interval-ms} (default 60s); the staleness threshold is
 * injected from {@code turkcell.outbox.reconciler.stale-threshold-ms}.
 */
public class OutboxStuckSweeper {

    private final OutboxReconciler outboxReconciler;
    private final Duration staleThreshold;

    public OutboxStuckSweeper(OutboxReconciler outboxReconciler, Duration staleThreshold) {
        this.outboxReconciler = outboxReconciler;
        this.staleThreshold = staleThreshold;
    }

    @Scheduled(fixedDelayString = "${turkcell.outbox.reconciler.sweep-interval-ms:60000}")
    public void sweep() {
        outboxReconciler.sweepStalePending(staleThreshold);
    }
}
