package com.techmarket.shop.service;

import java.io.Serializable;
import java.math.BigDecimal;

/** Normalised catalog search; its toString() is the Redis cache key, so it must be deterministic. */
public record ProductQuery(String keyword, Long category, BigDecimal minPrice, BigDecimal maxPrice,
                           BigDecimal rating, String sort, int page, int limit) implements Serializable {

    public static ProductQuery of(String keyword, Long category, BigDecimal minPrice, BigDecimal maxPrice,
                                  BigDecimal rating, String sort, Integer page, Integer limit) {
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim();
        int p = page == null || page < 1 ? 1 : page;
        int l = limit == null || limit < 1 ? 12 : Math.min(limit, 100);
        return new ProductQuery(kw, category, minPrice, maxPrice, rating, sort == null ? "newest" : sort, p, l);
    }
}
