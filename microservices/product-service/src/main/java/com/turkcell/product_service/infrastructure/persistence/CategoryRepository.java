package com.turkcell.product_service.infrastructure.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.turkcell.product_service.domain.Category;

public interface CategoryRepository extends JpaRepository<Category, UUID> {
}
