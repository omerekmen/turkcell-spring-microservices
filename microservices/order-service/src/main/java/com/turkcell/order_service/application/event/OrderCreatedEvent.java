package com.turkcell.order_service.application.event;

import java.math.BigDecimal;
import java.util.List;

/** Emitted when an order is created. product-service uses {@code items} to reserve stock. */
public record OrderCreatedEvent(
        String orderId,
        String customerId,
        BigDecimal totalAmount,
        List<Item> items) {

    public record Item(String productId, int quantity, BigDecimal unitPrice) {
    }
}
