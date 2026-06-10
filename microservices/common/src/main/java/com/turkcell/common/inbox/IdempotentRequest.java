package com.turkcell.common.inbox;

/**
 * Marks a mediator request (typically a command built from an incoming Kafka event) that must be
 * processed at most once. {@code InboxBehavior} records {@link #messageId()} in the inbox inside the
 * handler's transaction and skips the handler if the id was already seen.
 */
public interface IdempotentRequest {

    /** Stable, unique id of the originating message/event (e.g. the outbox event id). */
    String messageId();

    /** Logical event/message type, stored alongside the id for diagnostics. */
    default String eventType() {
        return getClass().getSimpleName();
    }
}
