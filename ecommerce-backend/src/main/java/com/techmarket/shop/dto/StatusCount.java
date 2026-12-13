package com.techmarket.shop.dto;

import com.techmarket.shop.domain.OrderStatus;

public record StatusCount(OrderStatus status, long count) {
}
