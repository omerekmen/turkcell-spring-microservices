package com.turkcell.payment_service.application.event;

import java.math.BigDecimal;

/** Event/topic names and payload contracts for payment-service's part of the saga. */
public final class PaymentEvents {

    public static final String AGGREGATE_TYPE = "payment";

    // Produced by payment-service
    public static final String PAYMENT_COMPLETED = "PaymentCompleted";
    public static final String PAYMENT_FAILED = "PaymentFailed";

    // Consumed by payment-service
    public static final String STOCK_RESERVED = "StockReserved";

    // Inbound payload
    public record StockReserved(String orderId, BigDecimal amount) {
    }

    // Outbound payloads
    public record PaymentCompleted(String orderId, String paymentId) {
    }

    public record PaymentFailed(String orderId, String reason) {
    }

    private PaymentEvents() {
    }
}
