package com.turkcell.common.autoconfigure;

import java.util.List;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.turkcell.common.exception.ExceptionLogWriter;
import com.turkcell.common.exception.GlobalExceptionHandler;

/**
 * Registers the shared {@link GlobalExceptionHandler} controller advice. Exception logs are written
 * to whatever {@link ExceptionLogWriter}s are present (the JDBC writer when log persistence is on).
 */
@AutoConfiguration
@ConditionalOnClass(RestControllerAdvice.class)
public class ExceptionHandlingAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public GlobalExceptionHandler globalExceptionHandler(Environment environment,
                                                         List<ExceptionLogWriter> exceptionLogWriters) {
        String serviceName = environment.getProperty("spring.application.name", "unknown");
        return new GlobalExceptionHandler(serviceName, exceptionLogWriters);
    }
}
