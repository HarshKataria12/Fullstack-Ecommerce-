package com.techmarket.shop.dto;

import com.techmarket.shop.domain.Product;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ProductDetailResponse(
        Long id, String name, String description, BigDecimal price, int stockQuantity, String imageUrl,
        Long categoryId, String categoryName, BigDecimal rating, int numReviews, Instant createdAt,
        List<ReviewResponse> reviews)
        implements Serializable {

    public static ProductDetailResponse from(Product p, List<ReviewResponse> reviews) {
        ProductResponse r = ProductResponse.from(p);
        return new ProductDetailResponse(
                r.id(), r.name(), r.description(), r.price(), r.stockQuantity(), r.imageUrl(),
                r.categoryId(), r.categoryName(), r.rating(), r.numReviews(), r.createdAt(), reviews);
    }
}
