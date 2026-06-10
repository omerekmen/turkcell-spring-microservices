package com.turkcell.payment_service.presentation.dto;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record PaymentRequest(
        @NotNull UUID orderId,
        @NotNull @Positive BigDecimal amount) {
}
