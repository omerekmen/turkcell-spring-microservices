package com.turkcell.common.mediator.security;

import com.turkcell.common.exception.UnauthorizedException;
import com.turkcell.common.mediator.pipeline.PipelineBehavior;
import com.turkcell.common.mediator.pipeline.RequestHandlerDelegate;
import org.springframework.core.annotation.Order;

import java.util.List;

@Order(10)
public class AuthorizationBehavior implements PipelineBehavior {

    private final List<AuthorizationRule> authorizationRules;

    public AuthorizationBehavior(List<AuthorizationRule> authorizationRules) {
        this.authorizationRules = authorizationRules;
    }

    @Override
    public boolean supports(Object request) {
        return true;
    }

    @Override
    public <R> R handle(Object request, RequestHandlerDelegate<R> next) {
        for (AuthorizationRule authorizationRule : authorizationRules) {
            if (authorizationRule.supports(request) && !authorizationRule.isAllowed(request)) {
                throw new UnauthorizedException(authorizationRule.denyMessage(request));
            }
        }
        return next.invoke();
    }
}