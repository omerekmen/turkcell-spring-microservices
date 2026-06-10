package com.turkcell.payment_service.presentation.dto;

import java.math.BigDecimal;
import java.util.UUID;

import com.turkcell.payment_service.domain.Payment;

public record PaymentResponse(
        UUID paymentId,
        UUID orderId,
        BigDecimal amount,
        String status) {

    public static PaymentResponse from(Payment payment) {
        return new PaymentResponse(payment.getId(), payment.getOrderId(), payment.getAmount(),
                payment.getStatus().name());
    }
}
