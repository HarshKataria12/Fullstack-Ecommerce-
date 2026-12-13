package com.techmarket.shop.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record ProfileUpdateRequest(
        @Size(max = 100) String name,
        @Email(message = "Email is invalid") @Size(max = 100) String email,
        @Size(min = 6, max = 72, message = "Password must be 6-72 characters") String password) {
}
