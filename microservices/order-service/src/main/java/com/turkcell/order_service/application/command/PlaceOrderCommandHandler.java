package com.turkcell.order_service.application.command;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.turkcell.common.mediator.cqrs.CommandHandler;
import com.turkcell.common.outbox.OutboxEventPublisher;
import com.turkcell.order_service.application.event.OrderCreatedEvent;
import com.turkcell.order_service.application.event.OrderEvents;
import com.turkcell.order_service.domain.Order;
import com.turkcell.order_service.domain.OrderItem;
import com.turkcell.order_service.infrastructure.persistence.OrderRepository;

@Component
public class PlaceOrderCommandHandler implements CommandHandler<PlaceOrderCommand, Order> {

    private static final Logger LOGGER = LoggerFactory.getLogger(PlaceOrderCommandHandler.class);

    private final OrderRepository orderRepository;
    private final OutboxEventPublisher outbox;

    public PlaceOrderCommandHandler(OrderRepository orderRepository, OutboxEventPublisher outbox) {
        this.orderRepository = orderRepository;
        this.outbox = outbox;
    }

    @Override
    public Class<PlaceOrderCommand> commandType() {
        return PlaceOrderCommand.class;
    }

    @Override
    public Order handle(PlaceOrderCommand command) {
        BigDecimal total = command.items().stream()
                .map(item -> item.unitPrice().multiply(BigDecimal.valueOf(item.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Order order = new Order(UUID.randomUUID(), command.customerId(), total);
        for (PlaceOrderCommand.Item item : command.items()) {
            order.addItem(new OrderItem(item.productId(), item.productName(), item.quantity(), item.unitPrice()));
        }
        orderRepository.save(order);

        List<OrderCreatedEvent.Item> eventItems = order.getItems().stream()
                .map(i -> new OrderCreatedEvent.Item(i.getProductId().toString(), i.getQuantity(), i.getUnitPrice()))
                .toList();
        outbox.publish(OrderEvents.AGGREGATE_TYPE, order.getId().toString(), OrderEvents.ORDER_CREATED,
                new OrderCreatedEvent(order.getId().toString(), command.customerId(), total, eventItems));

        LOGGER.info("Order {} placed (PENDING), OrderCreated queued to outbox", order.getId());
        return order;
    }
}
