package com.turkcell.common.outbox;

import java.util.Map;

public final class DebeziumMetadata {

    private DebeziumMetadata() {
    }

    public static Map<String, String> defaultMetadata(String topic, String key) {
        return Map.of(
                "debezium.topic", topic,
                "debezium.key", key
        );
    }
}