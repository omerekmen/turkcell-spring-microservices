package com.turkcell.common.web;

import java.io.IOException;

import org.springframework.web.filter.OncePerRequestFilter;

import com.turkcell.common.mediator.logging.RequestLogger;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Persists one {@code request_logs} row per HTTP request, for n-layered services that don't log via
 * the mediator. Opt-in ({@code turkcell.logging.http.enabled=true}). Skips actuator endpoints.
 */
public class HttpRequestLogFilter extends OncePerRequestFilter {

    private final RequestLogger requestLogger;

    public HttpRequestLogFilter(RequestLogger requestLogger) {
        this.requestLogger = requestLogger;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().startsWith("/actuator");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        long start = System.currentTimeMillis();
        boolean failed = false;
        try {
            filterChain.doFilter(request, response);
        } catch (Exception exception) {
            failed = true;
            throw exception;
        } finally {
            long duration = System.currentTimeMillis() - start;
            String requestType = request.getMethod() + " " + request.getRequestURI();
            boolean succeeded = !failed && response.getStatus() < 500;
            requestLogger.log(requestType, null, "status=" + response.getStatus(), duration, succeeded);
        }
    }
}
