package com.turkcell.common.outbox;

public class DefaultOutboxService implements OutboxService {

    private final OutboxStorePort outboxStorePort;

    public DefaultOutboxService(OutboxStorePort outboxStorePort) {
        this.outboxStorePort = outboxStorePort;
    }

    @Override
    public void add(OutboxRecord record) {
        outboxStorePort.save(record);
    }
}