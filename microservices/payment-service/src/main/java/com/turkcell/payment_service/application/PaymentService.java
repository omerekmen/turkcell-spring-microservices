package com.turkcell.payment_service.application;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.turkcell.common.inbox.InboxService;
import com.turkcell.common.outbox.OutboxEventPublisher;
import com.turkcell.payment_service.application.event.PaymentEvents;
import com.turkcell.payment_service.domain.Payment;
import com.turkcell.payment_service.domain.PaymentStatus;
import com.turkcell.payment_service.infrastructure.persistence.PaymentRepository;

@Service
public class PaymentService {

    private static final Logger LOGGER = LoggerFactory.getLogger(PaymentService.class);
    private static final double SUCCESS_RATE = 0.75;

    private final PaymentRepository paymentRepository;
    private final OutboxEventPublisher outbox;
    private final InboxService inboxService;

    public PaymentService(PaymentRepository paymentRepository, OutboxEventPublisher outbox, InboxService inboxService) {
        this.paymentRepository = paymentRepository;
        this.outbox = outbox;
        this.inboxService = inboxService;
    }

    /**
     * Saga path: triggered by StockReserved. Idempotent via the inbox (event id), then charges,
     * persists, and emits the result event — all in one transaction.
     */
    @Transactional
    public void processForSaga(String eventId, UUID orderId, BigDecimal amount) {
        if (!inboxService.markProcessed(eventId, PaymentEvents.STOCK_RESERVED)) {
            LOGGER.info("Skipping already-processed StockReserved eventId={} for order {}", eventId, orderId);
            return;
        }
        Payment payment = charge(orderId, amount);
        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            outbox.publish(PaymentEvents.AGGREGATE_TYPE, orderId.toString(), PaymentEvents.PAYMENT_COMPLETED,
                    new PaymentEvents.PaymentCompleted(orderId.toString(), payment.getId().toString()));
            LOGGER.info("Order {} payment SUCCESS, PaymentCompleted queued", orderId);
        } else {
            outbox.publish(PaymentEvents.AGGREGATE_TYPE, orderId.toString(), PaymentEvents.PAYMENT_FAILED,
                    new PaymentEvents.PaymentFailed(orderId.toString(), "payment declined"));
            LOGGER.info("Order {} payment FAILED, PaymentFailed queued", orderId);
        }
    }

    /** Standalone endpoint path: simulate a charge and persist it, without emitting saga events. */
    @Transactional
    public Payment simulate(UUID orderId, BigDecimal amount) {
        return charge(orderId, amount);
    }

    private Payment charge(UUID orderId, BigDecimal amount) {
        PaymentStatus status = ThreadLocalRandom.current().nextDouble() < SUCCESS_RATE
                ? PaymentStatus.SUCCESS
                : PaymentStatus.FAILED;
        return paymentRepository.save(new Payment(orderId, amount, status));
    }
}
