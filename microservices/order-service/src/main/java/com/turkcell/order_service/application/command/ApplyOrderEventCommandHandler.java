package com.turkcell.order_service.application.command;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.turkcell.common.mediator.cqrs.CommandHandler;
import com.turkcell.order_service.domain.Order;
import com.turkcell.order_service.infrastructure.persistence.OrderRepository;

@Component
public class ApplyOrderEventCommandHandler implements CommandHandler<ApplyOrderEventCommand, Void> {

    private static final Logger LOGGER = LoggerFactory.getLogger(ApplyOrderEventCommandHandler.class);

    private final OrderRepository orderRepository;

    public ApplyOrderEventCommandHandler(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Override
    public Class<ApplyOrderEventCommand> commandType() {
        return ApplyOrderEventCommand.class;
    }

    @Override
    public Void handle(ApplyOrderEventCommand command) {
        Order order = orderRepository.findById(command.orderId()).orElse(null);
        if (order == null) {
            LOGGER.warn("Saga reply {} for unknown order {}", command.transition(), command.orderId());
            return null;
        }
        boolean applied = switch (command.transition()) {
            case STOCK_RESERVED -> order.markStockReserved();
            case STOCK_REJECTED -> order.cancel("stock rejected: " + command.reason());
            case PAYMENT_COMPLETED -> order.confirm();
            case PAYMENT_FAILED -> order.cancel("payment failed: " + command.reason());
        };
        if (applied) {
            orderRepository.save(order);
            LOGGER.info("Order {} -> {} ({})", order.getId(), order.getStatus(), command.transition());
        } else {
            LOGGER.info("Order {} ignored out-of-order {} (current status {})",
                    order.getId(), command.transition(), order.getStatus());
        }
        return null;
    }
}
