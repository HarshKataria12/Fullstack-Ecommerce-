package com.techmarket.shop.domain;

import com.fasterxml.jackson.annotation.JsonValue;

public enum PaymentStatus {
    PENDING, PAID, FAILED, REFUNDED;

    @JsonValue
    public String json() {
        return name().toLowerCase();
    }
}
