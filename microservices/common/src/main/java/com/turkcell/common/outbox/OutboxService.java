package com.turkcell.common.outbox;

public interface OutboxService {

    void add(OutboxRecord record);
}