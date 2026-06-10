package com.turkcell.order_service.application.event;

/**
 * Event/topic names for the order saga. Outbox {@code aggregate_type} = {@link #AGGREGATE_TYPE};
 * {@code event_type} values double as Kafka topic names (via the Debezium Outbox Event Router).
 */
public final class OrderEvents {

    public static final String AGGREGATE_TYPE = "order";

    // Produced by order-service
    public static final String ORDER_CREATED = "OrderCreated";

    // Consumed by order-service (produced by product-service / payment-service)
    public static final String STOCK_RESERVED = "StockReserved";
    public static final String STOCK_REJECTED = "StockRejected";
    public static final String PAYMENT_COMPLETED = "PaymentCompleted";
    public static final String PAYMENT_FAILED = "PaymentFailed";

    private OrderEvents() {
    }
}
