package com.turkcell.order_service.application.query;

import java.util.UUID;

import com.turkcell.common.mediator.cqrs.Query;
import com.turkcell.order_service.domain.Order;

public record GetOrderQuery(UUID orderId) implements Query<Order> {
}
