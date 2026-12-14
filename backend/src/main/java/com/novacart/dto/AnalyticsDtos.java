package com.novacart.dto;

import java.math.BigDecimal;
import java.util.List;

public final class AnalyticsDtos {
    private AnalyticsDtos() {}

    public record ExecutiveSummaryDto(
        BigDecimal grossRevenue,
        BigDecimal grossProfit,
        Double profitMarginPct,
        Long totalOrders,
        Long totalCustomers,
        Long repeatCustomers,
        Double repeatPurchaseRatePct,
        BigDecimal averageOrderValue,
        Long totalUnitsSold
    ) {}

    public record MonthlyTrendDto(
        String monthKey,
        Long totalOrders,
        Long activeCustomers,
        BigDecimal revenue,
        BigDecimal avgOrderValue,
        BigDecimal prevMonthRevenue,
        Double momGrowthPct,
        BigDecimal cumulativeRevenue
    ) {}

    public record TopProductDto(
        Long revenueRank,
        String sku,
        String productName,
        String categoryName,
        Long unitsSold,
        BigDecimal totalRevenue,
        BigDecimal grossProfit,
        Double marginPct,
        Double revenueSharePct,
        String marginTier
    ) {}

    public record HighValueCustomerDto(
        Long valueRank,
        Long customerId,
        String fullName,
        String email,
        String region,
        String city,
        Long orderCount,
        BigDecimal totalSpent,
        BigDecimal avgOrderValue,
        String customerTier,
        String ltvBenchmark
    ) {}

    public record RepeatPurchaseBucketDto(
        String frequencyBucket,
        Long customerCount,
        BigDecimal bucketRevenue,
        Double revenueSharePct,
        Double avgDaysBetweenOrders
    ) {}

    public record RegionalSalesDto(
        String region,
        Long totalOrders,
        Long uniqueCustomers,
        BigDecimal totalRevenue,
        BigDecimal avgOrderValue,
        Double revenueSharePct,
        String topCategory
    ) {}

    public record PaymentMethodMetricDto(
        String paymentMethod,
        Long transactionCount,
        BigDecimal totalVolume,
        Double volumeSharePct
    ) {}

    public record SqlQuerySnippetDto(
        String id,
        String title,
        String sqlFeatures,
        String businessInsight,
        String sql
    ) {}

    public record AnalyticsDashboardDto(
        ExecutiveSummaryDto summary,
        List<MonthlyTrendDto> monthlyTrends,
        List<TopProductDto> topProducts,
        List<HighValueCustomerDto> highValueCustomers,
        List<RepeatPurchaseBucketDto> repeatPurchaseBehavior,
        List<RegionalSalesDto> regionalPerformance,
        List<PaymentMethodMetricDto> paymentMethods,
        List<SqlQuerySnippetDto> sqlShowcase
    ) {}
}
