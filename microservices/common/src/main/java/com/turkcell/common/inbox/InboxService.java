package com.turkcell.common.inbox;

public interface InboxService {

    /**
     * @return {@code true} if the message is new and should be processed, {@code false} if it was
     *         already handled (duplicate delivery).
     */
    boolean markProcessed(String messageId, String eventType);
}
