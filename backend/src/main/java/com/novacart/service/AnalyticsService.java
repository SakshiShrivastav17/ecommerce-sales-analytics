package com.novacart.service;

import com.novacart.dto.AnalyticsDtos.*;
import com.novacart.repository.SqlAnalyticsRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AnalyticsService {

    private final SqlAnalyticsRepository sqlAnalyticsRepository;

    public AnalyticsService(SqlAnalyticsRepository sqlAnalyticsRepository) {
        this.sqlAnalyticsRepository = sqlAnalyticsRepository;
    }

    public AnalyticsDashboardDto getFullDashboard() {
        return new AnalyticsDashboardDto(
            sqlAnalyticsRepository.fetchExecutiveSummary(),
            sqlAnalyticsRepository.fetchMonthlyRevenueTrends(),
            sqlAnalyticsRepository.fetchTopPerformingProducts(),
            sqlAnalyticsRepository.fetchHighValueCustomers(),
            sqlAnalyticsRepository.fetchRepeatPurchaseBehavior(),
            sqlAnalyticsRepository.fetchRegionalSalesPerformance(),
            sqlAnalyticsRepository.fetchPaymentMethodMetrics(),
            buildSqlShowcase()
        );
    }

    private List<SqlQuerySnippetDto> buildSqlShowcase() {
        return List.of(
            new SqlQuerySnippetDto(
                "monthly-trends",
                "Monthly Revenue Trends & MoM Growth",
                "CTE (WITH) + JOIN + LAG() Window + SUM() OVER Running Total + CASE",
                "Tracks revenue trajectory, order volume, AOV, month-over-month growth %, and cumulative revenue.",
                """
                WITH monthly_sales AS (
                    SELECT
                        TO_CHAR(DATE_TRUNC('month', o.ordered_at), 'YYYY-MM') AS month_key,
                        COUNT(DISTINCT o.id) AS total_orders,
                        ROUND(SUM(o.total_amount), 2) AS revenue,
                        ROUND(AVG(o.total_amount), 2) AS avg_order_value
                    FROM orders o
                    JOIN sales_transactions st ON st.order_id = o.id
                    WHERE o.status <> 'CANCELLED' AND st.payment_status = 'SUCCESS'
                    GROUP BY DATE_TRUNC('month', o.ordered_at)
                )
                SELECT
                    month_key, total_orders, revenue, avg_order_value,
                    LAG(revenue) OVER (ORDER BY month_key) AS prev_month_revenue,
                    CASE
                        WHEN LAG(revenue) OVER (ORDER BY month_key) IS NULL THEN NULL
                        ELSE ROUND(((revenue - LAG(revenue) OVER (ORDER BY month_key))
                            / LAG(revenue) OVER (ORDER BY month_key)) * 100.0, 2)
                    END AS mom_growth_pct,
                    ROUND(SUM(revenue) OVER (ORDER BY month_key), 2) AS cumulative_revenue
                FROM monthly_sales
                ORDER BY month_key;"""
            ),
            new SqlQuerySnippetDto(
                "top-products",
                "Top-Performing Products & Margin Tiers",
                "Multi-Table JOIN + CTE + DENSE_RANK() + Window Share + CASE",
                "Identifies revenue leaders, gross profit, margin %, and revenue share across categories.",
                """
                WITH product_metrics AS (
                    SELECT
                        p.sku, p.name AS product_name, c.name AS category_name,
                        SUM(oi.quantity) AS units_sold,
                        ROUND(SUM(oi.line_total), 2) AS total_revenue,
                        ROUND(SUM(oi.line_total - (oi.unit_cost * oi.quantity)), 2) AS gross_profit
                    FROM products p
                    JOIN categories c ON c.id = p.category_id
                    JOIN order_items oi ON oi.product_id = p.id
                    JOIN orders o ON o.id = oi.order_id
                    WHERE o.status <> 'CANCELLED'
                    GROUP BY p.sku, p.name, c.name
                )
                SELECT
                    DENSE_RANK() OVER (ORDER BY total_revenue DESC) AS revenue_rank,
                    sku, product_name, category_name, units_sold, total_revenue, gross_profit,
                    ROUND((total_revenue / SUM(total_revenue) OVER ()) * 100.0, 2) AS revenue_share_pct,
                    CASE
                        WHEN (gross_profit / total_revenue) >= 0.50 THEN 'High Margin'
                        WHEN (gross_profit / total_revenue) >= 0.38 THEN 'Healthy Margin'
                        ELSE 'Standard Margin'
                    END AS margin_tier
                FROM product_metrics;"""
            ),
            new SqlQuerySnippetDto(
                "high-value-customers",
                "High-Value Customers & LTV Segmentation",
                "CTE + Scalar Subquery + CASE Tiering + RANK() Window",
                "Segments customers into VIP, Loyal, Repeat, and One-Time tiers benchmarked against average LTV.",
                """
                WITH customer_summary AS (
                    SELECT
                        u.id AS customer_id, u.full_name, u.region,
                        COUNT(DISTINCT o.id) AS order_count,
                        ROUND(SUM(o.total_amount), 2) AS total_spent,
                        ROUND(AVG(o.total_amount), 2) AS avg_order_value
                    FROM users u
                    JOIN orders o ON o.customer_id = u.id
                    WHERE u.role = 'CUSTOMER' AND o.status <> 'CANCELLED'
                    GROUP BY u.id, u.full_name, u.region
                )
                SELECT
                    RANK() OVER (ORDER BY total_spent DESC) AS value_rank,
                    full_name, region, order_count, total_spent, avg_order_value,
                    CASE
                        WHEN total_spent >= 1200 AND order_count >= 4 THEN 'VIP'
                        WHEN total_spent >= 650 OR order_count >= 3 THEN 'Loyal'
                        WHEN order_count = 2 THEN 'Repeat'
                        ELSE 'One-Time'
                    END AS customer_tier,
                    CASE
                        WHEN total_spent > (SELECT AVG(total_spent) FROM customer_summary) THEN 'Above Average LTV'
                        ELSE 'Below Average LTV'
                    END AS ltv_benchmark
                FROM customer_summary;"""
            ),
            new SqlQuerySnippetDto(
                "repeat-purchase",
                "Repeat Purchase Behavior & Order Cadence",
                "Chained CTEs + LAG() PARTITION BY + Date Diff + CASE Buckets",
                "Measures buyer retention buckets and average days between repeat purchases.",
                """
                WITH ordered_history AS (
                    SELECT
                        o.customer_id, o.total_amount, o.ordered_at,
                        LAG(o.ordered_at) OVER (PARTITION BY o.customer_id ORDER BY o.ordered_at) AS prev_ordered_at
                    FROM orders o
                    WHERE o.status <> 'CANCELLED'
                ),
                customer_cadence AS (
                    SELECT
                        customer_id,
                        COUNT(*) AS order_count,
                        SUM(total_amount) AS customer_revenue,
                        AVG(EXTRACT(EPOCH FROM (ordered_at - prev_ordered_at)) / 86400.0) AS avg_days_between
                    FROM ordered_history
                    GROUP BY customer_id
                )
                SELECT
                    CASE
                        WHEN order_count >= 5 THEN '5+ Orders (Champion)'
                        WHEN order_count BETWEEN 3 AND 4 THEN '3-4 Orders (Loyal)'
                        WHEN order_count = 2 THEN '2 Orders (Repeat)'
                        ELSE '1 Order (One-Time)'
                    END AS frequency_bucket,
                    COUNT(*) AS customer_count,
                    ROUND(SUM(customer_revenue), 2) AS bucket_revenue,
                    ROUND(COALESCE(AVG(avg_days_between), 0), 1) AS avg_days_between_orders
                FROM customer_cadence
                GROUP BY 1;"""
            ),
            new SqlQuerySnippetDto(
                "regional-sales",
                "Regional Sales Performance & Top Category",
                "Multiple CTEs + ROW_NUMBER() PARTITION BY + Revenue Share",
                "Compares regional revenue, AOV, customer penetration, and the #1 product category per region.",
                """
                WITH regional_totals AS (
                    SELECT region, COUNT(DISTINCT id) AS total_orders,
                           COUNT(DISTINCT customer_id) AS unique_customers,
                           ROUND(SUM(total_amount), 2) AS total_revenue,
                           ROUND(AVG(total_amount), 2) AS avg_order_value
                    FROM orders WHERE status <> 'CANCELLED' GROUP BY region
                ),
                regional_categories AS (
                    SELECT o.region, c.name AS category_name,
                           ROW_NUMBER() OVER (PARTITION BY o.region ORDER BY SUM(oi.line_total) DESC) AS rn
                    FROM orders o
                    JOIN order_items oi ON oi.order_id = o.id
                    JOIN products p ON p.id = oi.product_id
                    JOIN categories c ON c.id = p.category_id
                    WHERE o.status <> 'CANCELLED'
                    GROUP BY o.region, c.name
                )
                SELECT rt.*, rc.category_name AS top_category
                FROM regional_totals rt
                LEFT JOIN regional_categories rc ON rc.region = rt.region AND rc.rn = 1
                ORDER BY rt.total_revenue DESC;"""
            )
        );
    }
}
