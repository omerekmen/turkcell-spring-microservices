package com.turkcell.common.mediator;

import com.turkcell.common.mediator.cqrs.Command;
import com.turkcell.common.mediator.cqrs.Event;
import com.turkcell.common.mediator.cqrs.Query;

public interface Mediator {

    <R> R send(Command<R> command);

    <R> R query(Query<R> query);

    void publish(Event event);
}