package com.techmarket.shop.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum Role {
    CUSTOMER, ADMIN;

    @JsonValue
    public String json() {
        return name().toLowerCase();
    }

    @JsonCreator
    public static Role fromJson(String value) {
        return value == null ? null : Role.valueOf(value.trim().toUpperCase());
    }
}
