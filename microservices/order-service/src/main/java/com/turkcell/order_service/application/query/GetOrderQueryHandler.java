package com.turkcell.order_service.application.query;

import org.springframework.stereotype.Component;

import com.turkcell.common.mediator.cqrs.QueryHandler;
import com.turkcell.order_service.domain.Order;
import com.turkcell.order_service.infrastructure.persistence.OrderRepository;

@Component
public class GetOrderQueryHandler implements QueryHandler<GetOrderQuery, Order> {

    private final OrderRepository orderRepository;

    public GetOrderQueryHandler(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Override
    public Class<GetOrderQuery> queryType() {
        return GetOrderQuery.class;
    }

    @Override
    public Order handle(GetOrderQuery query) {
        return orderRepository.findById(query.orderId())
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + query.orderId()));
    }
}
