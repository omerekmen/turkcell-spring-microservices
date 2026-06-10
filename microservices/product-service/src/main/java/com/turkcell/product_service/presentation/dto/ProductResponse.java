package com.turkcell.product_service.presentation.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductResponse(
        UUID id,
        UUID categoryId,
        String name,
        BigDecimal price,
        Integer availableQuantity,
        Integer reservedQuantity) {
}
