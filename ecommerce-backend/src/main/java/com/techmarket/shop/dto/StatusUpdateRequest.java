package com.techmarket.shop.dto;

import com.techmarket.shop.domain.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record StatusUpdateRequest(@NotNull(message = "Invalid status") OrderStatus status) {
}
