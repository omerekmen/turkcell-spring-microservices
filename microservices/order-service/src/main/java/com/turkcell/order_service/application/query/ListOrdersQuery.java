package com.turkcell.order_service.application.query;

import java.util.List;

import com.turkcell.common.mediator.cqrs.Query;
import com.turkcell.order_service.domain.Order;

public record ListOrdersQuery() implements Query<List<Order>> {
}
