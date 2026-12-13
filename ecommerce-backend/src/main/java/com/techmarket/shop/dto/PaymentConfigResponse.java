package com.techmarket.shop.dto;

public record PaymentConfigResponse(boolean stripeEnabled, boolean testMode, boolean codEnabled, String currency) {
}
