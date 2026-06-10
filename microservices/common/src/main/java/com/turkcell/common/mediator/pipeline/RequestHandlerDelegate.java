package com.turkcell.common.mediator.pipeline;

@FunctionalInterface
public interface RequestHandlerDelegate<R> {

    R invoke();
}