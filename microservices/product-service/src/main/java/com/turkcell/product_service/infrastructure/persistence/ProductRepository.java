package com.turkcell.product_service.infrastructure.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.turkcell.product_service.domain.Product;

public interface ProductRepository extends JpaRepository<Product, UUID> {
}
