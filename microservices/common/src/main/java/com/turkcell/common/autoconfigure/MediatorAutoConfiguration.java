package com.turkcell.common.autoconfigure;

import java.util.List;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.transaction.PlatformTransactionManager;

import com.turkcell.common.mediator.Mediator;
import com.turkcell.common.mediator.SpringMediator;
import com.turkcell.common.mediator.cqrs.CommandHandler;
import com.turkcell.common.mediator.cqrs.EventHandler;
import com.turkcell.common.mediator.cqrs.QueryHandler;
import com.turkcell.common.mediator.logging.LoggingBehavior;
import com.turkcell.common.mediator.logging.RequestLogWriter;
import com.turkcell.common.mediator.monitoring.PerformanceBehavior;
import com.turkcell.common.mediator.pipeline.PipelineBehavior;
import com.turkcell.common.mediator.security.AuthorizationBehavior;
import com.turkcell.common.mediator.security.AuthorizationRule;
import com.turkcell.common.mediator.transaction.TransactionBehavior;
import com.turkcell.common.mediator.validation.ValidationBehavior;

import jakarta.validation.Validator;

/**
 * Wires the in-process mediator and its pipeline behaviors. Always-on: Performance, Logging,
 * Authorization. Conditional: Validation (needs a {@link Validator}), Transaction (needs a
 * {@link PlatformTransactionManager}). The Inbox behavior is contributed by {@code InboxAutoConfiguration}.
 *
 * <p>Must be ordered AFTER the auto-configurations that create the transaction manager / validator,
 * otherwise the {@code @ConditionalOnBean} checks below evaluate before those beans exist and the
 * conditional behaviors (Transaction!) are silently skipped — which would break the transactional
 * outbox guarantee. {@code afterName} is used so common stays decoupled from those classes.
 */
@AutoConfiguration(afterName = {
        "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration",
        "org.springframework.boot.jdbc.autoconfigure.DataSourceTransactionManagerAutoConfiguration",
        "org.springframework.boot.transaction.autoconfigure.TransactionAutoConfiguration",
        "org.springframework.boot.validation.autoconfigure.ValidationAutoConfiguration"
})
public class MediatorAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(Mediator.class)
    public SpringMediator mediator(List<CommandHandler<?, ?>> commandHandlers,
                                   List<QueryHandler<?, ?>> queryHandlers,
                                   List<EventHandler<?>> eventHandlers,
                                   List<PipelineBehavior> pipelineBehaviors) {
        return new SpringMediator(commandHandlers, queryHandlers, eventHandlers, pipelineBehaviors);
    }

    @Bean
    @ConditionalOnMissingBean
    public PerformanceBehavior performanceBehavior(Environment environment) {
        long threshold = environment.getProperty("turkcell.mediator.performance.slow-threshold-ms", Long.class, 500L);
        return new PerformanceBehavior(threshold);
    }

    @Bean
    @ConditionalOnMissingBean
    public LoggingBehavior loggingBehavior(Environment environment, List<RequestLogWriter> requestLogWriters) {
        return new LoggingBehavior(serviceName(environment), requestLogWriters);
    }

    @Bean
    @ConditionalOnMissingBean
    public AuthorizationBehavior authorizationBehavior(List<AuthorizationRule> authorizationRules) {
        return new AuthorizationBehavior(authorizationRules);
    }

    @Bean
    @ConditionalOnBean(Validator.class)
    @ConditionalOnMissingBean
    public ValidationBehavior validationBehavior(Validator validator) {
        return new ValidationBehavior(validator);
    }

    @Bean
    @ConditionalOnBean(PlatformTransactionManager.class)
    @ConditionalOnMissingBean
    public TransactionBehavior transactionBehavior(PlatformTransactionManager transactionManager) {
        return new TransactionBehavior(transactionManager);
    }

    private static String serviceName(Environment environment) {
        return environment.getProperty("spring.application.name", "unknown");
    }
}
