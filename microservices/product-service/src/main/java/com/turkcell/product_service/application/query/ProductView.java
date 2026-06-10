package com.turkcell.product_service.application.query;

import java.math.BigDecimal;
import java.util.UUID;

/** Read model combining a product with its stock levels. */
public record ProductView(
        UUID id,
        UUID categoryId,
        String name,
        BigDecimal price,
        Integer availableQuantity,
        Integer reservedQuantity) {
}
