package com.techmarket.shop.service;

import java.util.UUID;

/** Whose cart it is: a logged-in user, or an anonymous browser identified by a client-generated UUID. */
public record CartOwner(String key, boolean guest) {
    public static CartOwner user(Long userId) {
        return new CartOwner("cart:user:" + userId, false);
    }

    public static CartOwner guest(String cartId) {
        try {
            return new CartOwner("cart:guest:" + UUID.fromString(cartId.trim()), true);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw ApiException.badRequest("A valid X-Cart-Id header is required");
        }
    }
}
