package com.turkcell.order_service.infrastructure.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.turkcell.order_service.domain.Order;

public interface OrderRepository extends JpaRepository<Order, UUID> {
}
