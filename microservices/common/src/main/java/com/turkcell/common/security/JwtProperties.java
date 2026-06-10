package com.turkcell.common.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "turkcell.security.jwt")
public class JwtProperties {

    /**
     * Toggles the JWT security auto-configuration. When false (default) no JWT beans are created.
     */
    private boolean enabled = false;

    /**
     * Base64-encoded HMAC signing secret. Required when {@link #enabled} is true.
     */
    private String secret;

    private long expirationInSeconds = 360000;

    private String issuer = "turkcell";

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public long getExpirationInSeconds() {
        return expirationInSeconds;
    }

    public void setExpirationInSeconds(long expirationInSeconds) {
        this.expirationInSeconds = expirationInSeconds;
    }

    public String getIssuer() {
        return issuer;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }
}
