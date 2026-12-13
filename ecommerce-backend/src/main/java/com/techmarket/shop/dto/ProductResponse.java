package com.techmarket.shop.dto;

import com.techmarket.shop.domain.Product;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;

public record ProductResponse(
        Long id, String name, String description, BigDecimal price, int stockQuantity, String imageUrl,
        Long categoryId, String categoryName, BigDecimal rating, int numReviews, Instant createdAt)
        implements Serializable {

    public static ProductResponse from(Product p) {
        return new ProductResponse(
                p.getId(), p.getName(), p.getDescription(), p.getPrice(), p.getStockQuantity(), p.getImageUrl(),
                p.getCategory() == null ? null : p.getCategory().getId(),
                p.getCategory() == null ? null : p.getCategory().getName(),
                p.getRating(), p.getNumReviews(), p.getCreatedAt());
    }
}
