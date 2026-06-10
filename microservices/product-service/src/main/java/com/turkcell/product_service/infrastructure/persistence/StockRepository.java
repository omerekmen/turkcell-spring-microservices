package com.turkcell.product_service.infrastructure.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.turkcell.product_service.domain.Stock;

public interface StockRepository extends JpaRepository<Stock, UUID> {
}
