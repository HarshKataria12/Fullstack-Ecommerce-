package com.techmarket.shop.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank(message = "Product name is required") @Size(max = 200) String name,
        String description,
        @NotNull(message = "Price is required") @DecimalMin(value = "0.00", message = "Price cannot be negative")
        @Digits(integer = 8, fraction = 2, message = "Price must have at most 2 decimals") BigDecimal price,
        @NotNull(message = "Stock quantity is required") @Min(value = 0, message = "Stock cannot be negative")
        Integer stockQuantity,
        @Size(max = 500) String imageUrl,
        Long categoryId) {
}
