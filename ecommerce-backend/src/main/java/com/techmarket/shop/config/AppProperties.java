package com.techmarket.shop.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String frontendUrl,
        String currency,
        BigDecimal taxRate,
        Jwt jwt,
        Admin admin,
        Cart cart,
        Cache cache,
        Stripe stripe) {

    public record Jwt(String secret, int expirationDays) {
    }

    public record Admin(String email, String password) {
    }

    public record Cart(int userTtlDays, int guestTtlDays) {
    }

    public record Cache(int ttlMinutes) {
    }

    public record Stripe(String secretKey, String webhookSecret, int checkoutMinutes) {
    }
}
