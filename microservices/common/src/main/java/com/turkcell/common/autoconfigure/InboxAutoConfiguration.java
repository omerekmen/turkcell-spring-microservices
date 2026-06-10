package com.turkcell.common.autoconfigure;

import javax.sql.DataSource;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.JdbcTemplateAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;

import com.turkcell.common.inbox.DefaultInboxService;
import com.turkcell.common.inbox.InboxBehavior;
import com.turkcell.common.inbox.InboxService;
import com.turkcell.common.inbox.InboxStorePort;
import com.turkcell.common.persistence.JdbcInboxStore;

/**
 * Opt-in inbox (idempotency) support. Enabled with {@code turkcell.inbox.enabled=true} and only when
 * a {@code DataSource}/{@code JdbcTemplate} is available. Provides the JDBC store, the service, and
 * the mediator {@link InboxBehavior}. The required table lives in {@code db/common-inbox.sql}.
 */
@AutoConfiguration(after = {DataSourceAutoConfiguration.class, JdbcTemplateAutoConfiguration.class})
@ConditionalOnClass(JdbcTemplate.class)
@ConditionalOnBean(DataSource.class)
@ConditionalOnProperty(prefix = "turkcell.inbox", name = "enabled", havingValue = "true")
public class InboxAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(InboxStorePort.class)
    public JdbcInboxStore inboxStorePort(JdbcTemplate jdbcTemplate) {
        return new JdbcInboxStore(jdbcTemplate);
    }

    @Bean
    @ConditionalOnMissingBean(InboxService.class)
    public DefaultInboxService inboxService(InboxStorePort inboxStorePort) {
        return new DefaultInboxService(inboxStorePort);
    }

    @Bean
    @ConditionalOnMissingBean(InboxBehavior.class)
    public InboxBehavior inboxBehavior(InboxService inboxService) {
        return new InboxBehavior(inboxService);
    }
}
