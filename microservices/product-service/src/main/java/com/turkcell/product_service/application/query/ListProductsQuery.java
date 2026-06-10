package com.turkcell.product_service.application.query;

import java.util.List;

import com.turkcell.common.mediator.cqrs.Query;

public record ListProductsQuery() implements Query<List<ProductView>> {
}
