package com.turkcell.common.mediator.pipeline;

public interface PipelineBehavior {

    boolean supports(Object request);

    <R> R handle(Object request, RequestHandlerDelegate<R> next);
}