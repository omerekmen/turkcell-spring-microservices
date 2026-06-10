package com.turkcell.product_service.application.query;

import java.util.UUID;

import com.turkcell.common.mediator.cqrs.Query;

public record GetProductQuery(UUID productId) implements Query<ProductView> {
}
