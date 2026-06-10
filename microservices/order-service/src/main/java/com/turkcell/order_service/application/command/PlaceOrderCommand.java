package com.turkcell.order_service.application.command;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import com.turkcell.common.mediator.cqrs.Command;
import com.turkcell.order_service.domain.Order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Place a new order. Validated by the mediator ValidationBehavior before the handler runs. */
public record PlaceOrderCommand(
        @NotBlank String customerId,
        @NotEmpty @Valid List<Item> items) implements Command<Order> {

    public record Item(
            @NotNull UUID productId,
            String productName,
            @Positive int quantity,
            @NotNull @Positive BigDecimal unitPrice) {
    }
}
