package com.turkcell.payment_service.infrastructure.messaging;

import java.util.UUID;
import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.turkcell.common.mediator.logging.RequestLogger;
import com.turkcell.common.outbox.OutboxReconciler;
import com.turkcell.payment_service.application.PaymentService;
import com.turkcell.payment_service.application.event.PaymentEvents;

/**
 * Spring Cloud Stream consumers for payment-service (n-layered). Processes StockReserved into a
 * payment (idempotent via the inbox) and logs the event to request_logs; reconciler consumers mark
 * this service's own outbox rows SENT.
 */
@Configuration
public class PaymentMessagingConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger(PaymentMessagingConfig.class);

    private final PaymentService paymentService;
    private final ObjectMapper objectMapper;
    private final RequestLogger requestLogger;
    private final OutboxReconciler reconciler;

    public PaymentMessagingConfig(PaymentService paymentService, ObjectMapper objectMapper,
                                  RequestLogger requestLogger, OutboxReconciler reconciler) {
        this.paymentService = paymentService;
        this.objectMapper = objectMapper;
        this.requestLogger = requestLogger;
        this.reconciler = reconciler;
    }

    @Bean
    public Consumer<String> stockReserved() {
        return payload -> {
            JsonNode node = readNode(payload);
            String eventId = node.path("eventId").asText();
            PaymentEvents.StockReserved event = treeToValue(node);
            LOGGER.info("Received StockReserved for order {} amount {} (eventId={})",
                    event.orderId(), event.amount(), eventId);

            long start = System.currentTimeMillis();
            boolean succeeded = false;
            try {
                paymentService.processForSaga(eventId, UUID.fromString(event.orderId()), event.amount());
                succeeded = true;
            } finally {
                requestLogger.log("StockReserved", payload, null, System.currentTimeMillis() - start, succeeded);
            }
        };
    }

    @Bean
    public Consumer<String> paymentCompleted() {
        return payload -> reconciler.markPublished(readNode(payload).path("eventId").asText());
    }

    @Bean
    public Consumer<String> paymentFailed() {
        return payload -> reconciler.markPublished(readNode(payload).path("eventId").asText());
    }

    private JsonNode readNode(String payload) {
        try {
            return objectMapper.readTree(payload);
        } catch (Exception exception) {
            throw new IllegalStateException("Invalid event payload: " + payload, exception);
        }
    }

    private PaymentEvents.StockReserved treeToValue(JsonNode node) {
        try {
            return objectMapper.treeToValue(node, PaymentEvents.StockReserved.class);
        } catch (Exception exception) {
            throw new IllegalStateException("Invalid StockReserved payload: " + node, exception);
        }
    }
}
