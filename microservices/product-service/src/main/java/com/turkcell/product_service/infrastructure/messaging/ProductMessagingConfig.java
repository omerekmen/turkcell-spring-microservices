package com.turkcell.product_service.infrastructure.messaging;

import java.util.List;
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
import com.turkcell.product_service.application.command.ReserveStockCommand;
import com.turkcell.product_service.application.command.ResolveReservationCommand;
import com.turkcell.product_service.application.command.ResolveReservationCommand.Resolution;
import com.turkcell.product_service.application.event.SagaPayloads;

/**
 * Spring Cloud Stream consumers for product-service (binder-agnostic). Saga events become idempotent
 * mediator commands; the reconciler consumers mark this service's own outbox rows SENT.
 */
@Configuration
public class ProductMessagingConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger(ProductMessagingConfig.class);

    private final Mediator mediator;
    private final ObjectMapper objectMapper;
    private final OutboxReconciler reconciler;

    public ProductMessagingConfig(Mediator mediator, ObjectMapper objectMapper, OutboxReconciler reconciler) {
        this.mediator = mediator;
        this.objectMapper = objectMapper;
        this.reconciler = reconciler;
    }

    @Bean
    public Consumer<String> orderCreated() {
        return payload -> {
            String eventId = readNode(payload).path("eventId").asText();
            SagaPayloads.OrderCreated event = readValue(payload, SagaPayloads.OrderCreated.class);
            LOGGER.info("Received OrderCreated for order {} (eventId={})", event.orderId(), eventId);
            List<ReserveStockCommand.Item> items = event.items().stream()
                    .map(i -> new ReserveStockCommand.Item(UUID.fromString(i.productId()), i.quantity()))
                    .toList();
            mediator.send(new ReserveStockCommand(UUID.fromString(event.orderId()), event.totalAmount(), items, eventId));
        };
    }

    @Bean
    public Consumer<String> paymentCompleted() {
        return payload -> resolve(payload, Resolution.CONFIRM);
    }

    @Bean
    public Consumer<String> paymentFailed() {
        return payload -> resolve(payload, Resolution.RELEASE);
    }

    @Bean
    public Consumer<String> stockReserved() {
        return payload -> reconciler.markPublished(readNode(payload).path("eventId").asText());
    }

    @Bean
    public Consumer<String> stockRejected() {
        return payload -> reconciler.markPublished(readNode(payload).path("eventId").asText());
    }

    private void resolve(String payload, Resolution resolution) {
        JsonNode node = readNode(payload);
        String eventId = node.path("eventId").asText();
        UUID orderId = UUID.fromString(node.path("orderId").asText());
        LOGGER.info("Received payment outcome {} for order {} (eventId={})", resolution, orderId, eventId);
        mediator.send(new ResolveReservationCommand(orderId, resolution, eventId));
    }

    private JsonNode readNode(String payload) {
        try {
            return objectMapper.readTree(payload);
        } catch (Exception exception) {
            throw new IllegalStateException("Invalid event payload: " + payload, exception);
        }
    }

    private <T> T readValue(String payload, Class<T> type) {
        try {
            return objectMapper.readValue(payload, type);
        } catch (Exception exception) {
            throw new IllegalStateException("Invalid event payload: " + payload, exception);
        }
    }
}
