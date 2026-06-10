package com.turkcell.common.mediator.cqrs;

public interface EventHandler<E extends Event> {

    Class<E> eventType();

    void handle(E event);
}