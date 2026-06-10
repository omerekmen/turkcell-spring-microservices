package com.turkcell.product_service.application.command;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import com.turkcell.common.inbox.IdempotentRequest;
import com.turkcell.common.mediator.cqrs.Command;

/** Reserve stock for an order (from OrderCreated). Idempotent via the originating event id. */
public record ReserveStockCommand(
        UUID orderId,
        BigDecimal amount,
        List<Item> items,
        String messageId) implements Command<Void>, IdempotentRequest {

    public record Item(UUID productId, int quantity) {
    }

    @Override
    public String eventType() {
        return "ReserveStock";
    }
}
