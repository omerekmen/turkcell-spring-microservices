package com.turkcell.order_service.application.query;

import java.util.List;

import org.springframework.stereotype.Component;

import com.turkcell.common.mediator.cqrs.QueryHandler;
import com.turkcell.order_service.domain.Order;
import com.turkcell.order_service.infrastructure.persistence.OrderRepository;

@Component
public class ListOrdersQueryHandler implements QueryHandler<ListOrdersQuery, List<Order>> {

    private final OrderRepository orderRepository;

    public ListOrdersQueryHandler(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Override
    public Class<ListOrdersQuery> queryType() {
        return ListOrdersQuery.class;
    }

    @Override
    public List<Order> handle(ListOrdersQuery query) {
        return orderRepository.findAll();
    }
}
