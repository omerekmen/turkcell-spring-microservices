package com.turkcell.product_service.application.query;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.turkcell.common.mediator.cqrs.QueryHandler;
import com.turkcell.product_service.domain.Product;
import com.turkcell.product_service.domain.Stock;
import com.turkcell.product_service.infrastructure.persistence.ProductRepository;
import com.turkcell.product_service.infrastructure.persistence.StockRepository;

/** Query handlers for the product read model (product joined with stock). */
public final class ProductQueryHandlers {

    private ProductQueryHandlers() {
    }

    private static ProductView toView(Product product, Stock stock) {
        return new ProductView(
                product.getId(),
                product.getCategoryId(),
                product.getName(),
                product.getPrice(),
                stock == null ? null : stock.getAvailableQuantity(),
                stock == null ? null : stock.getReservedQuantity());
    }

    @Component
    public static class ListProducts implements QueryHandler<ListProductsQuery, List<ProductView>> {

        private final ProductRepository productRepository;
        private final StockRepository stockRepository;

        public ListProducts(ProductRepository productRepository, StockRepository stockRepository) {
            this.productRepository = productRepository;
            this.stockRepository = stockRepository;
        }

        @Override
        public Class<ListProductsQuery> queryType() {
            return ListProductsQuery.class;
        }

        @Override
        public List<ProductView> handle(ListProductsQuery query) {
            return productRepository.findAll().stream()
                    .map(product -> toView(product, stockRepository.findById(product.getId()).orElse(null)))
                    .toList();
        }
    }

    @Component
    public static class GetProduct implements QueryHandler<GetProductQuery, ProductView> {

        private final ProductRepository productRepository;
        private final StockRepository stockRepository;

        public GetProduct(ProductRepository productRepository, StockRepository stockRepository) {
            this.productRepository = productRepository;
            this.stockRepository = stockRepository;
        }

        @Override
        public Class<GetProductQuery> queryType() {
            return GetProductQuery.class;
        }

        @Override
        public ProductView handle(GetProductQuery query) {
            UUID id = query.productId();
            Product product = productRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Product not found: " + id));
            return toView(product, stockRepository.findById(id).orElse(null));
        }
    }
}
