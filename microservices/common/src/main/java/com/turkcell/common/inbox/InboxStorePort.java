package com.turkcell.common.inbox;

public interface InboxStorePort {

    /**
     * Atomically records that a message has been received.
     *
     * @return {@code true} if this is the first time the id is seen (caller should process it),
     *         {@code false} if it was already recorded (caller should skip).
     */
    boolean record(String messageId, String eventType);
}
