package com.turkcell.common.api;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResult<T> {

    private boolean success;
    private int statusCode;
    private String message;
    private T data;
    private String logId;
    private LocalDateTime timestamp;

    public ApiResult() {
    }

    public ApiResult(boolean success, int statusCode, String message, T data, String logId, LocalDateTime timestamp) {
        this.success = success;
        this.statusCode = statusCode;
        this.message = message;
        this.data = data;
        this.logId = logId;
        this.timestamp = timestamp;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public void setStatusCode(int statusCode) {
        this.statusCode = statusCode;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }

    public String getLogId() {
        return logId;
    }

    public void setLogId(String logId) {
        this.logId = logId;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public static <T> ApiResultBuilder<T> builder() {
        return new ApiResultBuilder<>();
    }

    public static class ApiResultBuilder<T> {
        private boolean success;
        private int statusCode;
        private String message;
        private T data;
        private String logId;
        private LocalDateTime timestamp;

        public ApiResultBuilder<T> success(boolean success) {
            this.success = success;
            return this;
        }

        public ApiResultBuilder<T> statusCode(int statusCode) {
            this.statusCode = statusCode;
            return this;
        }

        public ApiResultBuilder<T> message(String message) {
            this.message = message;
            return this;
        }

        public ApiResultBuilder<T> data(T data) {
            this.data = data;
            return this;
        }

        public ApiResultBuilder<T> logId(String logId) {
            this.logId = logId;
            return this;
        }

        public ApiResultBuilder<T> timestamp(LocalDateTime timestamp) {
            this.timestamp = timestamp;
            return this;
        }

        public ApiResult<T> build() {
            return new ApiResult<>(success, statusCode, message, data, logId, timestamp);
        }
    }

    public static <T> ApiResult<T> success(int statusCode, String message, T data) {
        return ApiResult.<T>builder()
                .success(true)
                .statusCode(statusCode)
                .message(message)
                .data(data)
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ApiResult<T> success(String message, T data) {
        return success(200, message, data);
    }

    public static <T> ApiResult<T> success(int statusCode, String message) {
        return success(statusCode, message, null);
    }

    public static <T> ApiResult<T> error(int statusCode, String message, UUID logId) {
        return ApiResult.<T>builder()
                .success(false)
                .statusCode(statusCode)
                .message(message)
                .logId(logId.toString())
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ApiResult<T> error(String message, UUID logId) {
        return error(500, message, logId);
    }
}