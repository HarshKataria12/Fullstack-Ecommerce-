package com.techmarket.shop.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardResponse(
        BigDecimal revenue, long totalOrders, long totalUsers, long totalProducts,
        List<OrderResponse> recentOrders, List<StatusCount> ordersByStatus,
        List<MonthlySalesResponse> monthlySales, List<TopProduct> topProducts) {

    public record MonthlySalesResponse(String month, BigDecimal revenue, long orders) {
    }
}
