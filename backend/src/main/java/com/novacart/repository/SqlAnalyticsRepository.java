package com.novacart.repository;

import com.novacart.dto.AnalyticsDtos.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.util.List;

@Repository
public class SqlAnalyticsRepository {

    private final JdbcTemplate jdbcTemplate;
    private final boolean postgres;

    public SqlAnalyticsRepository(JdbcTemplate jdbcTemplate, DataSource dataSource) {
        this.jdbcTemplate = jdbcTemplate;
        boolean pg = false;
        try (Connection conn = dataSource.getConnection()) {
            String product = conn.getMetaData().getDatabaseProductName();
            pg = product != null && product.toLowerCase().contains("postgres");
        } catch (Exception ignored) {
            pg = false;
        }
        this.postgres = pg;
    }

    public ExecutiveSummaryDto fetchExecutiveSummary() {
        String sql = """
            WITH order_totals AS (
                SELECT
                    o.id AS order_id,
                    o.customer_id,
                    o.total_amount,
                    COALESCE((
                        SELECT SUM(oi.line_total - (oi.unit_cost * oi.quantity))
                        FROM order_items oi
                        WHERE oi.order_id = o.id
                    ), 0) AS order_profit,
                    COALESCE((
                        SELECT SUM(oi.quantity)
                        FROM order_items oi
                        WHERE oi.order_id = o.id
                    ), 0) AS order_units
                FROM orders o
                JOIN sales_transactions st ON st.order_id = o.id
                WHERE o.status <> 'CANCELLED'
                  AND st.payment_status = 'SUCCESS'
            ),
            customer_order_counts AS (
                SELECT
                    customer_id,
                    COUNT(order_id) AS orders_placed
                FROM order_totals
                GROUP BY customer_id
            )
            SELECT
                COALESCE(SUM(ot.total_amount), 0) AS gross_revenue,
                COALESCE(SUM(ot.order_profit), 0) AS gross_profit,
                CASE
                    WHEN COALESCE(SUM(ot.total_amount), 0) = 0 THEN 0.0
                    ELSE ROUND(CAST((SUM(ot.order_profit) / SUM(ot.total_amount)) * 100.0 AS NUMERIC(12, 4)), 2)
                END AS profit_margin_pct,
                COUNT(ot.order_id) AS total_orders,
                (SELECT COUNT(*) FROM customer_order_counts) AS total_customers,
                (SELECT COUNT(*) FROM customer_order_counts WHERE orders_placed >= 2) AS repeat_customers,
                CASE
                    WHEN (SELECT COUNT(*) FROM customer_order_counts) = 0 THEN 0.0
                    ELSE ROUND(CAST((CAST((SELECT COUNT(*) FROM customer_order_counts WHERE orders_placed >= 2) AS NUMERIC(12, 4))
                        / (SELECT COUNT(*) FROM customer_order_counts)) * 100.0 AS NUMERIC(12, 4)), 2)
                END AS repeat_purchase_rate_pct,
                COALESCE(ROUND(CAST(AVG(ot.total_amount) AS NUMERIC(12, 4)), 2), 0) AS average_order_value,
                COALESCE(SUM(ot.order_units), 0) AS total_units_sold
            FROM order_totals ot
            """;

        return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> new ExecutiveSummaryDto(
            rs.getBigDecimal("gross_revenue"),
            rs.getBigDecimal("gross_profit"),
            rs.getDouble("profit_margin_pct"),
            rs.getLong("total_orders"),
            rs.getLong("total_customers"),
            rs.getLong("repeat_customers"),
            rs.getDouble("repeat_purchase_rate_pct"),
            rs.getBigDecimal("average_order_value"),
            rs.getLong("total_units_sold")
        ));
    }

    public List<MonthlyTrendDto> fetchMonthlyRevenueTrends() {
        String sql = """
            WITH monthly_sales AS (
                SELECT
                    CAST(CAST(EXTRACT(YEAR FROM o.ordered_at) AS INTEGER) AS VARCHAR(4))
                        || '-' ||
                        CASE
                            WHEN CAST(EXTRACT(MONTH FROM o.ordered_at) AS INTEGER) < 10
                            THEN '0' || CAST(CAST(EXTRACT(MONTH FROM o.ordered_at) AS INTEGER) AS VARCHAR(2))
                            ELSE CAST(CAST(EXTRACT(MONTH FROM o.ordered_at) AS INTEGER) AS VARCHAR(2))
                        END AS month_key,
                    COUNT(DISTINCT o.id) AS total_orders,
                    COUNT(DISTINCT o.customer_id) AS active_customers,
                    ROUND(CAST(SUM(o.total_amount) AS NUMERIC(14, 4)), 2) AS revenue,
                    ROUND(CAST(AVG(o.total_amount) AS NUMERIC(14, 4)), 2) AS avg_order_value
                FROM orders o
                JOIN sales_transactions st ON st.order_id = o.id
                WHERE o.status <> 'CANCELLED'
                  AND st.payment_status = 'SUCCESS'
                GROUP BY
                    CAST(CAST(EXTRACT(YEAR FROM o.ordered_at) AS INTEGER) AS VARCHAR(4))
                    || '-' ||
                    CASE
                        WHEN CAST(EXTRACT(MONTH FROM o.ordered_at) AS INTEGER) < 10
                        THEN '0' || CAST(CAST(EXTRACT(MONTH FROM o.ordered_at) AS INTEGER) AS VARCHAR(2))
                        ELSE CAST(CAST(EXTRACT(MONTH FROM o.ordered_at) AS INTEGER) AS VARCHAR(2))
                    END
            ),
            trend_calc AS (
                SELECT
                    month_key,
                    total_orders,
                    active_customers,
                    revenue,
                    avg_order_value,
                    LAG(revenue) OVER (ORDER BY month_key) AS prev_month_revenue,
                    ROUND(CAST(SUM(revenue) OVER (ORDER BY month_key) AS NUMERIC(14, 4)), 2) AS cumulative_revenue
                FROM monthly_sales
            )
            SELECT
                month_key,
                total_orders,
                active_customers,
                revenue,
                avg_order_value,
                prev_month_revenue,
                CASE
                    WHEN prev_month_revenue IS NULL OR prev_month_revenue = 0 THEN NULL
                    ELSE ROUND(CAST(((revenue - prev_month_revenue) / prev_month_revenue) * 100.0 AS NUMERIC(12, 4)), 2)
                END AS mom_growth_pct,
                cumulative_revenue
            FROM trend_calc
            ORDER BY month_key
            """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            BigDecimal prev = rs.getBigDecimal("prev_month_revenue");
            Object momObj = rs.getObject("mom_growth_pct");
            Double mom = momObj == null ? null : ((Number) momObj).doubleValue();
            return new MonthlyTrendDto(
                rs.getString("month_key"),
                rs.getLong("total_orders"),
                rs.getLong("active_customers"),
                rs.getBigDecimal("revenue"),
                rs.getBigDecimal("avg_order_value"),
                prev,
                mom,
                rs.getBigDecimal("cumulative_revenue")
            );
        });
    }

    public List<TopProductDto> fetchTopPerformingProducts() {
        String sql = """
            WITH product_metrics AS (
                SELECT
                    p.id AS product_id,
                    p.sku,
                    p.name AS product_name,
                    c.name AS category_name,
                    SUM(oi.quantity) AS units_sold,
                    ROUND(CAST(SUM(oi.line_total) AS NUMERIC(14, 4)), 2) AS total_revenue,
                    ROUND(CAST(SUM(oi.line_total - (oi.unit_cost * oi.quantity)) AS NUMERIC(14, 4)), 2) AS gross_profit
                FROM products p
                JOIN categories c ON c.id = p.category_id
                JOIN order_items oi ON oi.product_id = p.id
                JOIN orders o ON o.id = oi.order_id
                WHERE o.status <> 'CANCELLED'
                GROUP BY p.id, p.sku, p.name, c.name
            )
            SELECT
                DENSE_RANK() OVER (ORDER BY total_revenue DESC) AS revenue_rank,
                sku,
                product_name,
                category_name,
                units_sold,
                total_revenue,
                gross_profit,
                CASE
                    WHEN total_revenue = 0 THEN 0.0
                    ELSE ROUND(CAST((gross_profit / total_revenue) * 100.0 AS NUMERIC(12, 4)), 2)
                END AS margin_pct,
                CASE
                    WHEN SUM(total_revenue) OVER () = 0 THEN 0.0
                    ELSE ROUND(CAST((total_revenue / SUM(total_revenue) OVER ()) * 100.0 AS NUMERIC(12, 4)), 2)
                END AS revenue_share_pct,
                CASE
                    WHEN total_revenue > 0 AND (gross_profit / total_revenue) >= 0.50 THEN 'High Margin'
                    WHEN total_revenue > 0 AND (gross_profit / total_revenue) >= 0.38 THEN 'Healthy Margin'
                    ELSE 'Standard Margin'
                END AS margin_tier
            FROM product_metrics
            ORDER BY revenue_rank, units_sold DESC
            """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> new TopProductDto(
            rs.getLong("revenue_rank"),
            rs.getString("sku"),
            rs.getString("product_name"),
            rs.getString("category_name"),
            rs.getLong("units_sold"),
            rs.getBigDecimal("total_revenue"),
            rs.getBigDecimal("gross_profit"),
            rs.getDouble("margin_pct"),
            rs.getDouble("revenue_share_pct"),
            rs.getString("margin_tier")
        ));
    }

    public List<HighValueCustomerDto> fetchHighValueCustomers() {
        String sql = """
            WITH customer_summary AS (
                SELECT
                    u.id AS customer_id,
                    u.full_name,
                    u.email,
                    u.region,
                    u.city,
                    COUNT(DISTINCT o.id) AS order_count,
                    ROUND(CAST(SUM(o.total_amount) AS NUMERIC(14, 4)), 2) AS total_spent,
                    ROUND(CAST(AVG(o.total_amount) AS NUMERIC(14, 4)), 2) AS avg_order_value
                FROM users u
                JOIN orders o ON o.customer_id = u.id
                WHERE u.role = 'CUSTOMER'
                  AND o.status <> 'CANCELLED'
                GROUP BY u.id, u.full_name, u.email, u.region, u.city
            )
            SELECT
                RANK() OVER (ORDER BY total_spent DESC) AS value_rank,
                customer_id,
                full_name,
                email,
                region,
                city,
                order_count,
                total_spent,
                avg_order_value,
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
            FROM customer_summary
            ORDER BY value_rank, full_name
            """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> new HighValueCustomerDto(
            rs.getLong("value_rank"),
            rs.getLong("customer_id"),
            rs.getString("full_name"),
            rs.getString("email"),
            rs.getString("region"),
            rs.getString("city"),
            rs.getLong("order_count"),
            rs.getBigDecimal("total_spent"),
            rs.getBigDecimal("avg_order_value"),
            rs.getString("customer_tier"),
            rs.getString("ltv_benchmark")
        ));
    }

    public List<RepeatPurchaseBucketDto> fetchRepeatPurchaseBehavior() {
        String daysDiffExpr = postgres
            ? "EXTRACT(EPOCH FROM (ordered_at - prev_ordered_at)) / 86400.0"
            : "CAST(TIMESTAMPDIFF(HOUR, prev_ordered_at, ordered_at) AS DOUBLE PRECISION) / 24.0";

        String sql = """
            WITH ordered_history AS (
                SELECT
                    o.customer_id,
                    o.id AS order_id,
                    o.total_amount,
                    o.ordered_at,
                    LAG(o.ordered_at) OVER (PARTITION BY o.customer_id ORDER BY o.ordered_at) AS prev_ordered_at
                FROM orders o
                WHERE o.status <> 'CANCELLED'
            ),
            customer_cadence AS (
                SELECT
                    customer_id,
                    COUNT(*) AS order_count,
                    ROUND(CAST(SUM(total_amount) AS NUMERIC(14, 4)), 2) AS customer_revenue,
                    AVG(CASE WHEN prev_ordered_at IS NOT NULL THEN %s ELSE NULL END) AS avg_days_between
                FROM ordered_history
                GROUP BY customer_id
            ),
            bucketed AS (
                SELECT
                    CASE
                        WHEN order_count >= 5 THEN '5+ Orders (Champion)'
                        WHEN order_count BETWEEN 3 AND 4 THEN '3-4 Orders (Loyal)'
                        WHEN order_count = 2 THEN '2 Orders (Repeat)'
                        ELSE '1 Order (One-Time)'
                    END AS frequency_bucket,
                    COUNT(*) AS customer_count,
                    ROUND(CAST(SUM(customer_revenue) AS NUMERIC(14, 4)), 2) AS bucket_revenue,
                    ROUND(CAST(COALESCE(AVG(avg_days_between), 0) AS NUMERIC(10, 2)), 1) AS avg_days_between_orders
                FROM customer_cadence
                GROUP BY
                    CASE
                        WHEN order_count >= 5 THEN '5+ Orders (Champion)'
                        WHEN order_count BETWEEN 3 AND 4 THEN '3-4 Orders (Loyal)'
                        WHEN order_count = 2 THEN '2 Orders (Repeat)'
                        ELSE '1 Order (One-Time)'
                    END
            )
            SELECT
                frequency_bucket,
                customer_count,
                bucket_revenue,
                CASE
                    WHEN SUM(bucket_revenue) OVER () = 0 THEN 0.0
                    ELSE ROUND(CAST((bucket_revenue / SUM(bucket_revenue) OVER ()) * 100.0 AS NUMERIC(12, 4)), 2)
                END AS revenue_share_pct,
                avg_days_between_orders
            FROM bucketed
            ORDER BY bucket_revenue DESC
            """.formatted(daysDiffExpr);

        return jdbcTemplate.query(sql, (rs, rowNum) -> new RepeatPurchaseBucketDto(
            rs.getString("frequency_bucket"),
            rs.getLong("customer_count"),
            rs.getBigDecimal("bucket_revenue"),
            rs.getDouble("revenue_share_pct"),
            rs.getDouble("avg_days_between_orders")
        ));
    }

    public List<RegionalSalesDto> fetchRegionalSalesPerformance() {
        String sql = """
            WITH regional_totals AS (
                SELECT
                    o.region,
                    COUNT(DISTINCT o.id) AS total_orders,
                    COUNT(DISTINCT o.customer_id) AS unique_customers,
                    ROUND(CAST(SUM(o.total_amount) AS NUMERIC(14, 4)), 2) AS total_revenue,
                    ROUND(CAST(AVG(o.total_amount) AS NUMERIC(14, 4)), 2) AS avg_order_value
                FROM orders o
                WHERE o.status <> 'CANCELLED'
                GROUP BY o.region
            ),
            regional_categories AS (
                SELECT
                    o.region,
                    c.name AS category_name,
                    SUM(oi.line_total) AS category_revenue,
                    ROW_NUMBER() OVER (PARTITION BY o.region ORDER BY SUM(oi.line_total) DESC) AS rn
                FROM orders o
                JOIN order_items oi ON oi.order_id = o.id
                JOIN products p ON p.id = oi.product_id
                JOIN categories c ON c.id = p.category_id
                WHERE o.status <> 'CANCELLED'
                GROUP BY o.region, c.name
            )
            SELECT
                rt.region,
                rt.total_orders,
                rt.unique_customers,
                rt.total_revenue,
                rt.avg_order_value,
                CASE
                    WHEN SUM(rt.total_revenue) OVER () = 0 THEN 0.0
                    ELSE ROUND(CAST((rt.total_revenue / SUM(rt.total_revenue) OVER ()) * 100.0 AS NUMERIC(12, 4)), 2)
                END AS revenue_share_pct,
                COALESCE(rc.category_name, 'General') AS top_category
            FROM regional_totals rt
            LEFT JOIN regional_categories rc ON rc.region = rt.region AND rc.rn = 1
            ORDER BY rt.total_revenue DESC
            """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> new RegionalSalesDto(
            rs.getString("region"),
            rs.getLong("total_orders"),
            rs.getLong("unique_customers"),
            rs.getBigDecimal("total_revenue"),
            rs.getBigDecimal("avg_order_value"),
            rs.getDouble("revenue_share_pct"),
            rs.getString("top_category")
        ));
    }

    public List<PaymentMethodMetricDto> fetchPaymentMethodMetrics() {
        String sql = """
            WITH pm_totals AS (
                SELECT
                    st.payment_method,
                    COUNT(*) AS transaction_count,
                    ROUND(CAST(SUM(st.amount) AS NUMERIC(14, 4)), 2) AS total_volume
                FROM sales_transactions st
                WHERE st.payment_status = 'SUCCESS'
                GROUP BY st.payment_method
            )
            SELECT
                payment_method,
                transaction_count,
                total_volume,
                CASE
                    WHEN SUM(total_volume) OVER () = 0 THEN 0.0
                    ELSE ROUND(CAST((total_volume / SUM(total_volume) OVER ()) * 100.0 AS NUMERIC(12, 4)), 2)
                END AS volume_share_pct
            FROM pm_totals
            ORDER BY total_volume DESC
            """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> new PaymentMethodMetricDto(
            rs.getString("payment_method"),
            rs.getLong("transaction_count"),
            rs.getBigDecimal("total_volume"),
            rs.getDouble("volume_share_pct")
        ));
    }
}
