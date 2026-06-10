package com.turkcell.product_service.presentation;

import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.turkcell.common.api.ApiResult;
import com.turkcell.common.mediator.Mediator;
import com.turkcell.product_service.application.query.GetProductQuery;
import com.turkcell.product_service.application.query.ListProductsQuery;
import com.turkcell.product_service.application.query.ProductView;
import com.turkcell.product_service.presentation.dto.ProductResponse;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final Mediator mediator;

    public ProductController(Mediator mediator) {
        this.mediator = mediator;
    }

    @GetMapping
    public ApiResult<List<ProductResponse>> list() {
        List<ProductResponse> products = mediator.query(new ListProductsQuery()).stream()
                .map(ProductController::toResponse).toList();
        return ApiResult.success("Products retrieved", products);
    }

    @GetMapping("/{id}")
    public ApiResult<ProductResponse> get(@PathVariable UUID id) {
        return ApiResult.success("Product retrieved", toResponse(mediator.query(new GetProductQuery(id))));
    }

    private static ProductResponse toResponse(ProductView view) {
        return new ProductResponse(view.id(), view.categoryId(), view.name(), view.price(),
                view.availableQuantity(), view.reservedQuantity());
    }
}
