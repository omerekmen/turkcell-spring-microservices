package com.turkcell.order_service.presentation.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.turkcell.order_service.domain.Order;

public record OrderResponse(
        UUID id,
        String customerId,
        String status,
        BigDecimal totalAmount,
        String failureReason,
        Instant createdAt,
        List<Item> items) {

    public record Item(UUID productId, String productName, int quantity, BigDecimal unitPrice) {
    }

    public static OrderResponse from(Order order) {
        List<Item> items = order.getItems().stream()
                .map(i -> new Item(i.getProductId(), i.getProductName(), i.getQuantity(), i.getUnitPrice()))
                .toList();
        return new OrderResponse(order.getId(), order.getCustomerId(), order.getStatus().name(),
                order.getTotalAmount(), order.getFailureReason(), order.getCreatedAt(), items);
    }
}
