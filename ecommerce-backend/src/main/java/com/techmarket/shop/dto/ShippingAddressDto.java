package com.techmarket.shop.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Field names match the storefront's shipping form. */
public record ShippingAddressDto(
        @NotBlank(message = "First name is required") @Size(max = 100) String firstName,
        @NotBlank(message = "Last name is required") @Size(max = 100) String lastName,
        @NotBlank(message = "Email is required") @Email(message = "Email is invalid") @Size(max = 100) String email,
        @Size(max = 30) String phone,
        @NotBlank(message = "Address is required") @Size(max = 255) String shippingAddressLine,
        @NotBlank(message = "City is required") @Size(max = 100) String shippingCity,
        @Size(max = 100) String shippingState,
        @Size(max = 20) String shippingPostalCode,
        @NotBlank(message = "Country is required") @Size(max = 100) String shippingCountry,
        @Size(max = 50) String shippingMethod) {
}
