package com.turkcell.common.inbox;

public class DefaultInboxService implements InboxService {

    private final InboxStorePort inboxStorePort;

    public DefaultInboxService(InboxStorePort inboxStorePort) {
        this.inboxStorePort = inboxStorePort;
    }

    @Override
    public boolean markProcessed(String messageId, String eventType) {
        return inboxStorePort.record(messageId, eventType);
    }
}
