package com.turkcell.common.api;

import java.time.Instant;
import java.util.Map;

public record ApiErrorResponse(String message, Map<String, String> fieldErrors, Instant timestamp) {
}