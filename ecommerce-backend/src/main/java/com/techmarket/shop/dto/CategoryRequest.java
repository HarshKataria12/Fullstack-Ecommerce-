package com.techmarket.shop.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank(message = "Category name is required") @Size(max = 100) String name,
        String description,
        @Size(max = 500) String imageUrl) {
}
