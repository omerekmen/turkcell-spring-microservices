package com.turkcell.product_service.application.event;

import java.math.BigDecimal;
import java.util.List;

/** JSON payload contracts product-service consumes and produces in the saga. */
public final class SagaPayloads {

    // Inbound
    public record OrderCreated(String orderId, String customerId, BigDecimal totalAmount, List<Item> items) {
        public record Item(String productId, int quantity, BigDecimal unitPrice) {
        }
    }

    public record PaymentCompleted(String orderId, String paymentId) {
    }

    public record PaymentFailed(String orderId, String reason) {
    }

    // Outbound
    public record StockReserved(String orderId, BigDecimal amount) {
    }

    public record StockRejected(String orderId, String reason) {
    }

    private SagaPayloads() {
    }
}
