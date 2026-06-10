package com.turkcell.common.autoconfigure;

import java.util.List;

import javax.sql.DataSource;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.JdbcTemplateAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.filter.OncePerRequestFilter;

import com.turkcell.common.mediator.logging.RequestLogWriter;
import com.turkcell.common.mediator.logging.RequestLogger;
import com.turkcell.common.persistence.JdbcExceptionLogWriter;
import com.turkcell.common.persistence.JdbcRequestLogWriter;
import com.turkcell.common.web.HttpRequestLogFilter;

/**
 * Opt-in JDBC-backed persistence for exception and request logs. Enabled with
 * {@code turkcell.logging.persistence.enabled=true} (default on when a {@code DataSource} exists).
 * The required tables live in {@code db/common-logs.sql}.
 *
 * <p>Also exposes a {@link RequestLogger} (n-layered counterpart to the mediator LoggingBehavior)
 * and, when {@code turkcell.logging.http.enabled=true}, an {@link HttpRequestLogFilter} so services
 * without the mediator still persist a request_logs row per HTTP request.
 */
@AutoConfiguration(after = {DataSourceAutoConfiguration.class, JdbcTemplateAutoConfiguration.class})
@ConditionalOnClass(JdbcTemplate.class)
@ConditionalOnBean(DataSource.class)
@ConditionalOnProperty(prefix = "turkcell.logging.persistence", name = "enabled", havingValue = "true", matchIfMissing = true)
public class LogPersistenceAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public JdbcExceptionLogWriter jdbcExceptionLogWriter(JdbcTemplate jdbcTemplate) {
        return new JdbcExceptionLogWriter(jdbcTemplate);
    }

    @Bean
    @ConditionalOnMissingBean
    public JdbcRequestLogWriter jdbcRequestLogWriter(JdbcTemplate jdbcTemplate) {
        return new JdbcRequestLogWriter(jdbcTemplate);
    }

    @Bean
    @ConditionalOnMissingBean
    public RequestLogger requestLogger(Environment environment, List<RequestLogWriter> requestLogWriters) {
        String serviceName = environment.getProperty("spring.application.name", "unknown");
        return new RequestLogger(serviceName, requestLogWriters);
    }

    @Bean
    @ConditionalOnClass(OncePerRequestFilter.class)
    @ConditionalOnProperty(prefix = "turkcell.logging.http", name = "enabled", havingValue = "true")
    @ConditionalOnMissingBean
    public HttpRequestLogFilter httpRequestLogFilter(RequestLogger requestLogger) {
        return new HttpRequestLogFilter(requestLogger);
    }
}
