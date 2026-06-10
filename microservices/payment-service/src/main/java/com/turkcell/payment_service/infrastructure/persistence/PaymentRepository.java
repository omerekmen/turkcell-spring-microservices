package com.turkcell.payment_service.infrastructure.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.turkcell.payment_service.domain.Payment;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {
}
