package com.turkcell.common.autoconfigure;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.web.context.annotation.RequestScope;

import com.turkcell.common.security.JwtAuthFilter;
import com.turkcell.common.security.JwtProperties;
import com.turkcell.common.security.JwtService;
import com.turkcell.common.security.UserContext;

import io.jsonwebtoken.Jwts;

/**
 * Opt-in JWT security stack. Enabled with {@code turkcell.security.jwt.enabled=true}; the secret
 * is supplied via {@code turkcell.security.jwt.secret}. Provides token issuing/validation, a
 * request-scoped {@link UserContext}, and a filter that populates it on each request.
 */
@AutoConfiguration
@ConditionalOnClass(Jwts.class)
@ConditionalOnProperty(prefix = "turkcell.security.jwt", name = "enabled", havingValue = "true")
@EnableConfigurationProperties(JwtProperties.class)
public class JwtSecurityAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public JwtService jwtService(JwtProperties jwtProperties) {
        return new JwtService(jwtProperties);
    }

    @Bean
    @RequestScope
    @ConditionalOnMissingBean
    public UserContext userContext() {
        return new UserContext();
    }

    @Bean
    @ConditionalOnMissingBean
    public JwtAuthFilter jwtAuthFilter(JwtService jwtService, UserContext userContext) {
        return new JwtAuthFilter(jwtService, userContext);
    }
}
