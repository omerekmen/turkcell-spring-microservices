package com.turkcell.common.security;

import java.util.Collections;
import java.util.List;

/**
 * Per-request holder for the authenticated principal. Registered as a request-scoped bean by
 * {@code JwtSecurityAutoConfiguration}; the JWT filter populates it on each incoming request.
 */
public class UserContext {

    private String userId;
    private String email;
    private List<String> roles = Collections.emptyList();
    private boolean authenticated = false;

    public void setUser(String userId, String email, List<String> roles) {
        this.authenticated = true;
        this.userId = userId;
        this.email = email;
        this.roles = roles == null ? Collections.emptyList() : roles;
    }

    public String getUserId() {
        return userId;
    }

    public String getEmail() {
        return email;
    }

    public List<String> getRoles() {
        return roles;
    }

    public boolean isAuthenticated() {
        return authenticated;
    }
}
