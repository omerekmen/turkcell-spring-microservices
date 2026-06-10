package com.turkcell.product_service.application.command;

import java.util.UUID;

import com.turkcell.common.inbox.IdempotentRequest;
import com.turkcell.common.mediator.cqrs.Command;

/** Confirm (payment ok) or release (payment failed, compensation) an order's stock reservation. */
public record ResolveReservationCommand(
        UUID orderId,
        Resolution resolution,
        String messageId) implements Command<Void>, IdempotentRequest {

    public enum Resolution {
        CONFIRM,
        RELEASE
    }

    @Override
    public String eventType() {
        return "ResolveReservation:" + resolution;
    }
}
