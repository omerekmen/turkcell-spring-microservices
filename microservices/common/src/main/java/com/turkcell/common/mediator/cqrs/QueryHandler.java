package com.turkcell.common.mediator.cqrs;

public interface QueryHandler<Q extends Query<R>, R> {

    Class<Q> queryType();

    R handle(Q query);
}