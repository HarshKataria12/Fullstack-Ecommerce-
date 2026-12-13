package com.techmarket.shop.dto;

import java.math.BigDecimal;

/** "id" is the product id, matching what the storefront already uses for cart lines. */
public record CartItemResponse(Long id, String name, BigDecimal price, String imageUrl, int stockQuantity, int qty) {
}
