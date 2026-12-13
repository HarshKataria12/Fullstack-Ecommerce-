package com.techmarket.shop.dto;

import java.math.BigDecimal;

public record TopProduct(String productName, long totalSold, BigDecimal totalRevenue) {
}
