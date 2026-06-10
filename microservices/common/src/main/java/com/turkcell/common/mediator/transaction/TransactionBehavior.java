package com.turkcell.common.mediator.transaction;

import org.springframework.core.annotation.Order;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.turkcell.common.mediator.cqrs.Command;
import com.turkcell.common.mediator.cqrs.Query;
import com.turkcell.common.mediator.pipeline.PipelineBehavior;
import com.turkcell.common.mediator.pipeline.RequestHandlerDelegate;

/**
 * Wraps command/query handling in a transaction so the handler's DB writes and any outbox/inbox
 * inserts commit atomically. Queries run read-only. Runs outside InboxBehavior so the idempotency
 * insert participates in the same transaction.
 */
@Order(60)
public class TransactionBehavior implements PipelineBehavior {

    private final PlatformTransactionManager transactionManager;

    public TransactionBehavior(PlatformTransactionManager transactionManager) {
        this.transactionManager = transactionManager;
    }

    @Override
    public boolean supports(Object request) {
        return request instanceof Command<?> || request instanceof Query<?>;
    }

    @Override
    public <R> R handle(Object request, RequestHandlerDelegate<R> next) {
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        if (request instanceof Query<?>) {
            template.setReadOnly(true);
        }
        return template.execute(status -> next.invoke());
    }
}
