package com.techmarket.shop.dto;

import com.techmarket.shop.domain.OrderItem;

import java.math.BigDecimal;

public record OrderItemResponse(Long id, Long productId, String productName, String productImage,
                                BigDecimal price, int quantity) {
    public static OrderItemResponse from(OrderItem i) {
        return new OrderItemResponse(i.getId(), i.getProductId(), i.getProductName(), i.getProductImage(),
                i.getPrice(), i.getQuantity());
    }
}
