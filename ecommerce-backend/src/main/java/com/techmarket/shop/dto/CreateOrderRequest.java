package com.techmarket.shop.dto;

import com.techmarket.shop.domain.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/** Items come from the server-side cart and prices are recomputed, so none are accepted from the client. */
public record CreateOrderRequest(
        @NotNull(message = "Shipping address is required") @Valid ShippingAddressDto shippingAddress,
        @NotNull(message = "A payment method is required") PaymentMethod paymentMethod,
        String promoCode) {
}
