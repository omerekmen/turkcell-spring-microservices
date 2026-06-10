package com.turkcell.common.mediator.security;

public interface AuthorizationRule {

    boolean supports(Object request);

    boolean isAllowed(Object request);

    default String denyMessage(Object request) {
        return "Forbidden";
    }
}