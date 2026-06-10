package com.turkcell.order_service.infrastructure.messaging;

import java.util.UUID;
import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.turkcell.common.mediator.Mediator;
import com.turkcell.common.outbox.OutboxReconciler;
import com.turkcell.order_service.application.command.ApplyOrderEventCommand;
import com.turkcell.order_service.application.command.ApplyOrderEventCommand.Transition;

/**
 * Spring Cloud Stream consumers (binder-agnostic). Each {@code Consumer<String>} bean is bound to a
 * Kafka topic via configuration ({@code spring.cloud.stream.bindings.<bean>-in-0.destination}); the
 * binder can be swapped (RabbitMQ, etc.) without touching this code. Saga replies are dispatched as
 * idempotent commands; the reconciler consumer marks this service's own outbox rows SENT.
 */
@Configuration
public class OrderMessagingConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger(OrderMessagingConfig.class);

    private final Mediator mediator;
    private final ObjectMapper objectMapper;
    private final OutboxReconciler reconciler;

    public OrderMessagingConfig(Mediator mediator, ObjectMapper objectMapper, OutboxReconciler reconciler) {
        this.mediator = mediator;
        this.objectMapper = objectMapper;
        this.reconciler = reconciler;
    }

    @Bean
    public Consumer<String> stockReserved() {
        return payload -> apply(payload, Transition.STOCK_RESERVED);
    }

    @Bean
    public Consumer<String> stockRejected() {
        return payload -> apply(payload, Transition.STOCK_REJECTED);
    }

    @Bean
    public Consumer<String> paymentCompleted() {
        return payload -> apply(payload, Transition.PAYMENT_COMPLETED);
    }

    @Bean
    public Consumer<String> paymentFailed() {
        return payload -> apply(payload, Transition.PAYMENT_FAILED);
    }

    /** Confirms publication of this service's own OrderCreated events. */
    @Bean
    public Consumer<String> orderPublished() {
        return payload -> reconciler.markPublished(readNode(payload).path("eventId").asText());
    }

    private void apply(String payload, Transition transition) {
        JsonNode node = readNode(payload);
        String eventId = node.path("eventId").asText();
        UUID orderId = UUID.fromString(node.path("orderId").asText());
        String reason = node.path("reason").asText(null);
        LOGGER.info("Received {} for order {} (eventId={})", transition, orderId, eventId);
        mediator.send(new ApplyOrderEventCommand(orderId, transition, reason, eventId));
    }

    private JsonNode readNode(String payload) {
        try {
            return objectMapper.readTree(payload);
        } catch (Exception exception) {
            throw new IllegalStateException("Invalid event payload: " + payload, exception);
        }
    }
}
