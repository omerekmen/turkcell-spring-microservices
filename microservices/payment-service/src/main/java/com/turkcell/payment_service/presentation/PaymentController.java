package com.turkcell.payment_service.presentation;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.turkcell.common.api.ApiResult;
import com.turkcell.payment_service.application.PaymentService;
import com.turkcell.payment_service.domain.Payment;
import com.turkcell.payment_service.presentation.dto.PaymentRequest;
import com.turkcell.payment_service.presentation.dto.PaymentResponse;

import jakarta.validation.Valid;

/** Simple standalone payment simulation endpoint (~75% success). Does not drive the saga. */
@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public ApiResult<PaymentResponse> pay(@Valid @RequestBody PaymentRequest request) {
        Payment payment = paymentService.simulate(request.orderId(), request.amount());
        return ApiResult.success("Payment processed", PaymentResponse.from(payment));
    }
}
