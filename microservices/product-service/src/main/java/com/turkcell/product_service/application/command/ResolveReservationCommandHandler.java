package com.turkcell.product_service.application.command;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.turkcell.common.mediator.cqrs.CommandHandler;
import com.turkcell.product_service.domain.StockReservation;
import com.turkcell.product_service.infrastructure.persistence.StockRepository;
import com.turkcell.product_service.infrastructure.persistence.StockReservationRepository;

@Component
public class ResolveReservationCommandHandler implements CommandHandler<ResolveReservationCommand, Void> {

    private static final Logger LOGGER = LoggerFactory.getLogger(ResolveReservationCommandHandler.class);

    private final StockRepository stockRepository;
    private final StockReservationRepository reservationRepository;

    public ResolveReservationCommandHandler(StockRepository stockRepository,
                                            StockReservationRepository reservationRepository) {
        this.stockRepository = stockRepository;
        this.reservationRepository = reservationRepository;
    }

    @Override
    public Class<ResolveReservationCommand> commandType() {
        return ResolveReservationCommand.class;
    }

    @Override
    public Void handle(ResolveReservationCommand command) {
        List<StockReservation> reservations = reservationRepository.findByOrderId(command.orderId());
        for (StockReservation reservation : reservations) {
            stockRepository.findById(reservation.getProductId()).ifPresent(stock -> {
                if (command.resolution() == ResolveReservationCommand.Resolution.CONFIRM) {
                    stock.confirmReservation(reservation.getQuantity());
                } else {
                    stock.releaseReservation(reservation.getQuantity());
                }
            });
        }
        reservationRepository.deleteByOrderId(command.orderId());
        LOGGER.info("Order {} reservation {} ({} items)", command.orderId(), command.resolution(), reservations.size());
        return null;
    }
}
