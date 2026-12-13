package com.techmarket.shop.dto;

/** checkoutUrl is set only for card payments: the browser must be sent there to pay on Stripe. */
public record CheckoutResponse(OrderResponse order, String checkoutUrl) {
}
