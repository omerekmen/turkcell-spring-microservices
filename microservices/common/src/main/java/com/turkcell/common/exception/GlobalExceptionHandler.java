package com.turkcell.common.exception;

import com.turkcell.common.api.ApiResult;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private final String serviceName;
    private final List<ExceptionLogWriter> exceptionLogWriters;

    public GlobalExceptionHandler(String serviceName, List<ExceptionLogWriter> exceptionLogWriters) {
        this.serviceName = serviceName;
        this.exceptionLogWriters = exceptionLogWriters;
    }

    @ExceptionHandler(RequestValidationException.class)
    public ResponseEntity<ApiResult<Map<String, String>>> handleRequestValidation(RequestValidationException exception, WebRequest request) {
        UUID logId = logException(exception, request, HttpStatus.BAD_REQUEST);
        ApiResult<Map<String, String>> response = ApiResult.error(HttpStatus.BAD_REQUEST.value(), exception.getMessage(), logId);
        response.setData(exception.getFieldErrors());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiResult<Void>> handleApiException(ApiException exception, WebRequest request) {
        UUID logId = logException(exception, request, exception.getStatus());
        return build(exception.getStatus(), exception.getMessage(), logId);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResult<Map<String, String>>> handleValidation(MethodArgumentNotValidException exception, WebRequest request) {
        UUID logId = logException(exception, request, HttpStatus.BAD_REQUEST);
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError fieldError : exception.getBindingResult().getFieldErrors()) {
            fieldErrors.put(fieldError.getField(), fieldError.getDefaultMessage());
        }
        ApiResult<Map<String, String>> response = ApiResult.error(HttpStatus.BAD_REQUEST.value(), "Validation failed", logId);
        response.setData(fieldErrors);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(UnauthenticatedException.class)
    public ResponseEntity<Object> handleUnauthenticated(UnauthenticatedException exception, WebRequest request) {
        UUID logId = logException(exception, request, HttpStatus.UNAUTHORIZED);
        String message = exception.getMessage() != null ? exception.getMessage() : "Unauthenticated";
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ApiResult.error(HttpStatus.UNAUTHORIZED.value(), message, logId));
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<Object> handleUnauthorized(UnauthorizedException exception, WebRequest request) {
        UUID logId = logException(exception, request, HttpStatus.FORBIDDEN);
        String message = exception.getMessage() != null ? exception.getMessage() : "Forbidden";
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiResult.error(HttpStatus.FORBIDDEN.value(), message, logId));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResult<Void>> handleUnexpected(Exception exception, WebRequest request) {
        UUID logId = logException(exception, request, HttpStatus.INTERNAL_SERVER_ERROR);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error", logId);
    }

    private ResponseEntity<ApiResult<Void>> build(HttpStatus status, String message, UUID logId) {
        return ResponseEntity.status(status).body(ApiResult.error(status.value(), message, logId));
    }

    private UUID logException(Exception exception, WebRequest request, HttpStatus status) {
        UUID logId = UUID.randomUUID();
        String httpMethod = null;
        String requestUri = request.getDescription(false);
        if (request instanceof ServletWebRequest servletWebRequest) {
            httpMethod = servletWebRequest.getHttpMethod() == null ? null : servletWebRequest.getHttpMethod().name();
            requestUri = servletWebRequest.getRequest().getRequestURI();
        }

        ExceptionLogEntry entry = new ExceptionLogEntry(
                logId,
                serviceName,
                exception.getClass().getName(),
                exception.getMessage(),
                stackTrace(exception),
                httpMethod,
                requestUri,
                status.value(),
                Instant.now());

        for (ExceptionLogWriter writer : exceptionLogWriters) {
            try {
                writer.write(entry);
            } catch (Exception ignore) {
                // Any writer is optional; failing one must not break error responses.
            }
        }
        return logId;
    }

    private String stackTrace(Exception exception) {
        StringWriter stringWriter = new StringWriter();
        PrintWriter printWriter = new PrintWriter(stringWriter);
        exception.printStackTrace(printWriter);
        return stringWriter.toString();
    }
}
