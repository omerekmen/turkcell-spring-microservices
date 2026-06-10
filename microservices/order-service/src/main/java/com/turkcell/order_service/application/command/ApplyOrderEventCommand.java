package com.turkcell.order_service.application.command;

import java.util.UUID;

import com.turkcell.common.inbox.IdempotentRequest;
import com.turkcell.common.mediator.cqrs.Command;

/**
 * Applies a saga reply to an order's status. Idempotent: the originating event id ({@code messageId})
 * is deduped by the inbox so a redelivered Kafka event is applied at most once.
 */
public record ApplyOrderEventCommand(
        UUID orderId,
        Transition transition,
        String reason,
        String messageId) implements Command<Void>, IdempotentRequest {

    public enum Transition {
        STOCK_RESERVED,
        STOCK_REJECTED,
        PAYMENT_COMPLETED,
        PAYMENT_FAILED
    }

    @Override
    public String eventType() {
        return transition.name();
    }
}
