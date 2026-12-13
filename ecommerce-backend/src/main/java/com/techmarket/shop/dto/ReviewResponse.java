package com.techmarket.shop.dto;

import java.io.Serializable;
import java.time.Instant;

public record ReviewResponse(Long id, int rating, String comment, Instant createdAt, Long userId, String userName)
        implements Serializable {
}
