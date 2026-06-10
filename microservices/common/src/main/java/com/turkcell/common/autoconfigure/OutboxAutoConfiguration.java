package com.turkcell.common.autoconfigure;

import javax.sql.DataSource;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import java.time.Duration;

import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.JdbcTemplateAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.turkcell.common.outbox.DefaultOutboxService;
import com.turkcell.common.outbox.OutboxEventPublisher;
import com.turkcell.common.outbox.OutboxReconciler;
import com.turkcell.common.outbox.OutboxService;
import com.turkcell.common.outbox.OutboxStorePort;
import com.turkcell.common.outbox.OutboxStuckSweeper;
import com.turkcell.common.persistence.JdbcOutboxStorePort;

/**
 * Opt-in transactional outbox support. Enabled with {@code turkcell.outbox.enabled=true} and only
 * when a {@code DataSource}/{@code JdbcTemplate} is available. The required table lives in
 * {@code db/common-outbox.sql}. The JDBC store joins the caller's transaction so events are
 * persisted atomically with business changes.
 */
@AutoConfiguration(after = {DataSourceAutoConfiguration.class, JdbcTemplateAutoConfiguration.class})
@ConditionalOnClass(JdbcTemplate.class)
@ConditionalOnBean(DataSource.class)
@ConditionalOnProperty(prefix = "turkcell.outbox", name = "enabled", havingValue = "true")
@EnableScheduling
public class OutboxAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(OutboxStorePort.class)
    public JdbcOutboxStorePort outboxStorePort(JdbcTemplate jdbcTemplate) {
        return new JdbcOutboxStorePort(jdbcTemplate);
    }

    @Bean
    @ConditionalOnMissingBean(OutboxService.class)
    public DefaultOutboxService outboxService(OutboxStorePort outboxStorePort) {
        return new DefaultOutboxService(outboxStorePort);
    }

    @Bean
    @ConditionalOnMissingBean(OutboxEventPublisher.class)
    public OutboxEventPublisher outboxEventPublisher(OutboxService outboxService, ObjectMapper objectMapper) {
        return new OutboxEventPublisher(outboxService, objectMapper);
    }

    @Bean
    @ConditionalOnMissingBean(OutboxReconciler.class)
    public OutboxReconciler outboxReconciler(OutboxStorePort outboxStorePort) {
        return new OutboxReconciler(outboxStorePort);
    }

    @Bean
    @ConditionalOnMissingBean(OutboxStuckSweeper.class)
    public OutboxStuckSweeper outboxStuckSweeper(OutboxReconciler outboxReconciler, Environment environment) {
        long thresholdMs = environment.getProperty("turkcell.outbox.reconciler.stale-threshold-ms", Long.class, 30000L);
        return new OutboxStuckSweeper(outboxReconciler, Duration.ofMillis(thresholdMs));
    }
}
