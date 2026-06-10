package com.turkcell.product_service.application.event;

/** Event/topic names for product-service's part of the order saga. */
public final class ProductEvents {

    public static final String AGGREGATE_TYPE = "product";

    // Produced by product-service
    public static final String STOCK_RESERVED = "StockReserved";
    public static final String STOCK_REJECTED = "StockRejected";

    // Consumed by product-service
    public static final String ORDER_CREATED = "OrderCreated";
    public static final String PAYMENT_COMPLETED = "PaymentCompleted";
    public static final String PAYMENT_FAILED = "PaymentFailed";

    private ProductEvents() {
    }
}
