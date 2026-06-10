package com.turkcell.common.inbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;

import com.turkcell.common.mediator.pipeline.PipelineBehavior;
import com.turkcell.common.mediator.pipeline.RequestHandlerDelegate;

/**
 * Idempotency guard for {@link IdempotentRequest} commands. Runs inside the transaction (after
 * {@code TransactionBehavior}) so the inbox insert and the handler's writes commit together: if the
 * message id was already recorded, the handler is skipped; otherwise it runs and the id is persisted.
 */
@Order(70)
public class InboxBehavior implements PipelineBehavior {

    private static final Logger LOGGER = LoggerFactory.getLogger(InboxBehavior.class);

    private final InboxService inboxService;

    public InboxBehavior(InboxService inboxService) {
        this.inboxService = inboxService;
    }

    @Override
    public boolean supports(Object request) {
        return request instanceof IdempotentRequest;
    }

    @Override
    public <R> R handle(Object request, RequestHandlerDelegate<R> next) {
        IdempotentRequest idempotent = (IdempotentRequest) request;
        if (!inboxService.markProcessed(idempotent.messageId(), idempotent.eventType())) {
            LOGGER.info("Skipping already-processed message id={} type={}",
                    idempotent.messageId(), idempotent.eventType());
            return null;
        }
        return next.invoke();
    }
}
