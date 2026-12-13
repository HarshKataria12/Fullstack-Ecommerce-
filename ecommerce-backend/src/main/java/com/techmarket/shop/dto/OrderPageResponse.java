package com.techmarket.shop.dto;

import java.util.List;

public record OrderPageResponse(List<OrderResponse> orders, long total, int page) {
}
