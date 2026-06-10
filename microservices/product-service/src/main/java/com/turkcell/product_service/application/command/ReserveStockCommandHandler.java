package com.turkcell.product_service.application.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.turkcell.common.mediator.cqrs.CommandHandler;
import com.turkcell.common.outbox.OutboxEventPublisher;
import com.turkcell.product_service.application.event.ProductEvents;
import com.turkcell.product_service.application.event.SagaPayloads;
import com.turkcell.product_service.domain.Stock;
import com.turkcell.product_service.domain.StockReservation;
import com.turkcell.product_service.infrastructure.persistence.StockRepository;
import com.turkcell.product_service.infrastructure.persistence.StockReservationRepository;

@Component
public class ReserveStockCommandHandler implements CommandHandler<ReserveStockCommand, Void> {

    private static final Logger LOGGER = LoggerFactory.getLogger(ReserveStockCommandHandler.class);

    private final StockRepository stockRepository;
    private final StockReservationRepository reservationRepository;
    private final OutboxEventPublisher outbox;

    public ReserveStockCommandHandler(StockRepository stockRepository,
                                      StockReservationRepository reservationRepository,
                                      OutboxEventPublisher outbox) {
        this.stockRepository = stockRepository;
        this.reservationRepository = reservationRepository;
        this.outbox = outbox;
    }

    @Override
    public Class<ReserveStockCommand> commandType() {
        return ReserveStockCommand.class;
    }

    @Override
    public Void handle(ReserveStockCommand command) {
        String orderId = command.orderId().toString();

        List<Stock> toReserve = new ArrayList<>();
        for (ReserveStockCommand.Item item : command.items()) {
            Optional<Stock> stock = stockRepository.findById(item.productId());
            if (stock.isEmpty()) {
                reject(orderId, "unknown product " + item.productId());
                return null;
            }
            if (!stock.get().canReserve(item.quantity())) {
                reject(orderId, "insufficient stock for product " + item.productId());
                return null;
            }
            toReserve.add(stock.get());
        }

        for (int i = 0; i < command.items().size(); i++) {
            ReserveStockCommand.Item item = command.items().get(i);
            Stock stock = toReserve.get(i);
            stock.reserve(item.quantity());
            stockRepository.save(stock);
            reservationRepository.save(new StockReservation(command.orderId(), stock.getProductId(), item.quantity()));
        }

        outbox.publish(ProductEvents.AGGREGATE_TYPE, orderId, ProductEvents.STOCK_RESERVED,
                new SagaPayloads.StockReserved(orderId, command.amount()));
        LOGGER.info("Order {} stock reserved, StockReserved queued", orderId);
        return null;
    }

    private void reject(String orderId, String reason) {
        outbox.publish(ProductEvents.AGGREGATE_TYPE, orderId, ProductEvents.STOCK_REJECTED,
                new SagaPayloads.StockRejected(orderId, reason));
        LOGGER.info("Order {} stock rejected: {}", orderId, reason);
    }
}
