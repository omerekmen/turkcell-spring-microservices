package com.turkcell.common.mediator;

import com.turkcell.common.mediator.cqrs.Command;
import com.turkcell.common.mediator.cqrs.CommandHandler;
import com.turkcell.common.mediator.cqrs.Event;
import com.turkcell.common.mediator.cqrs.EventHandler;
import com.turkcell.common.mediator.cqrs.Query;
import com.turkcell.common.mediator.cqrs.QueryHandler;
import com.turkcell.common.mediator.pipeline.PipelineBehavior;
import com.turkcell.common.mediator.pipeline.RequestHandlerDelegate;
import org.springframework.core.annotation.AnnotationAwareOrderComparator;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SpringMediator implements Mediator {

    private final Map<Class<?>, CommandHandler<?, ?>> commandHandlers;
    private final Map<Class<?>, QueryHandler<?, ?>> queryHandlers;
    private final Map<Class<?>, EventHandler<?>> eventHandlers;
    private final List<PipelineBehavior> pipelineBehaviors;

    public SpringMediator(List<CommandHandler<?, ?>> commandHandlers,
                          List<QueryHandler<?, ?>> queryHandlers,
                          List<EventHandler<?>> eventHandlers,
                          List<PipelineBehavior> pipelineBehaviors) {
        this.commandHandlers = new HashMap<>();
        for (CommandHandler<?, ?> handler : commandHandlers) {
            this.commandHandlers.put(handler.commandType(), handler);
        }
        this.queryHandlers = new HashMap<>();
        for (QueryHandler<?, ?> handler : queryHandlers) {
            this.queryHandlers.put(handler.queryType(), handler);
        }
        this.eventHandlers = new HashMap<>();
        for (EventHandler<?> handler : eventHandlers) {
            this.eventHandlers.put(handler.eventType(), handler);
        }
        this.pipelineBehaviors = pipelineBehaviors.stream()
                .sorted(AnnotationAwareOrderComparator.INSTANCE)
                .toList();
    }

    @Override
    public <R> R send(Command<R> command) {
        return runThroughPipeline(command, () -> dispatchCommand(command));
    }

    @Override
    public <R> R query(Query<R> query) {
        return runThroughPipeline(query, () -> dispatchQuery(query));
    }

    @Override
    public void publish(Event event) {
        runThroughPipeline(event, () -> {
            dispatchEvent(event);
            return null;
        });
    }

    @SuppressWarnings("unchecked")
    private <R> R dispatchCommand(Command<R> command) {
        CommandHandler<Command<R>, R> handler = (CommandHandler<Command<R>, R>) commandHandlers.get(command.getClass());
        if (handler == null) {
            throw new IllegalStateException("No command handler registered for " + command.getClass().getName());
        }
        return handler.handle(command);
    }

    @SuppressWarnings("unchecked")
    private <R> R dispatchQuery(Query<R> query) {
        QueryHandler<Query<R>, R> handler = (QueryHandler<Query<R>, R>) queryHandlers.get(query.getClass());
        if (handler == null) {
            throw new IllegalStateException("No query handler registered for " + query.getClass().getName());
        }
        return handler.handle(query);
    }

    @SuppressWarnings("unchecked")
    private void dispatchEvent(Event event) {
        EventHandler<Event> handler = (EventHandler<Event>) eventHandlers.get(event.getClass());
        if (handler != null) {
            handler.handle(event);
        }
    }

    private <R> R runThroughPipeline(Object request, RequestHandlerDelegate<R> terminal) {
        RequestHandlerDelegate<R> chain = terminal;
        for (int index = pipelineBehaviors.size() - 1; index >= 0; index--) {
            PipelineBehavior behavior = pipelineBehaviors.get(index);
            if (behavior.supports(request)) {
                RequestHandlerDelegate<R> next = chain;
                chain = () -> behavior.handle(request, next);
            }
        }
        return chain.invoke();
    }
}