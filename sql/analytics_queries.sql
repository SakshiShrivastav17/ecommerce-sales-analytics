-- ============================================================================
-- NovaCart — PostgreSQL Sales & Customer Analytics Queries
-- Demonstrates: JOINs, Aggregations, CTEs, Subqueries, CASE, Window Functions
-- ============================================================================

-- 1. MONTHLY REVENUE TRENDS (CTE + LAG() MoM Growth + Running Cumulative Sum)
WITH monthly_sales AS (
    SELECT
        TO_CHAR(DATE_TRUNC('month', o.ordered_at), 'YYYY-MM') AS month_key,
        COUNT(DISTINCT o.id) AS total_orders,
        COUNT(DISTINCT o.customer_id) AS active_customers,
        ROUND(SUM(o.total_amount), 2) AS revenue,
        ROUND(AVG(o.total_amount), 2) AS avg_order_value
    FROM orders o
    JOIN sales_transactions st ON st.order_id = o.id
    WHERE o.status <> 'CANCELLED'
      AND st.payment_status = 'SUCCESS'
    GROUP BY DATE_TRUNC('month', o.ordered_at)
)
SELECT
    month_key,
    total_orders,
    active_customers,
    revenue,
    avg_order_value,
    LAG(revenue) OVER (ORDER BY month_key) AS prev_month_revenue,
    CASE
        WHEN LAG(revenue) OVER (ORDER BY month_key) IS NULL THEN NULL
        WHEN LAG(revenue) OVER (ORDER BY month_key) = 0 THEN 0
        ELSE ROUND(((revenue - LAG(revenue) OVER (ORDER BY month_key))
            / LAG(revenue) OVER (ORDER BY month_key)) * 100.0, 2)
    END AS mom_growth_pct,
    ROUND(SUM(revenue) OVER (ORDER BY month_key), 2) AS cumulative_revenue
FROM monthly_sales
ORDER BY month_key;


-- 2. TOP-PERFORMING PRODUCTS (JOINs + CTE + DENSE_RANK + CASE Margin Tiers)
WITH product_metrics AS (
    SELECT
        p.id AS product_id,
        p.sku,
        p.name AS product_name,
        c.name AS category_name,
        SUM(oi.quantity) AS units_sold,
        ROUND(SUM(oi.line_total), 2) AS total_revenue,
        ROUND(SUM(oi.line_total - (oi.unit_cost * oi.quantity)), 2) AS gross_profit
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
    ROUND((gross_profit / NULLIF(total_revenue, 0)) * 100.0, 2) AS margin_pct,
    ROUND((total_revenue / NULLIF(SUM(total_revenue) OVER (), 0)) * 100.0, 2) AS revenue_share_pct,
    CASE
        WHEN (gross_profit / NULLIF(total_revenue, 0)) >= 0.50 THEN 'High Margin'
        WHEN (gross_profit / NULLIF(total_revenue, 0)) >= 0.35 THEN 'Healthy Margin'
        ELSE 'Standard Margin'
    END AS margin_tier
FROM product_metrics
ORDER BY revenue_rank, units_sold DESC;


-- 3. HIGH-VALUE CUSTOMERS & SEGMENTATION (CTE + Subquery + CASE + RANK)
WITH customer_summary AS (
    SELECT
        u.id AS customer_id,
        u.full_name,
        u.email,
        u.region,
        u.city,
        COUNT(DISTINCT o.id) AS order_count,
        ROUND(SUM(o.total_amount), 2) AS total_spent,
        ROUND(AVG(o.total_amount), 2) AS avg_order_value,
        MIN(o.ordered_at) AS first_purchase_at,
        MAX(o.ordered_at) AS last_purchase_at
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
        WHEN total_spent >= 1500 AND order_count >= 4 THEN 'VIP'
        WHEN total_spent >= 700 OR order_count >= 3 THEN 'Loyal'
        WHEN order_count = 2 THEN 'Repeat'
        ELSE 'One-Time'
    END AS customer_tier,
    CASE
        WHEN total_spent > (SELECT AVG(total_spent) FROM customer_summary) THEN 'Above Average LTV'
        ELSE 'Below Average LTV'
    END AS ltv_benchmark
FROM customer_summary
ORDER BY value_rank;


-- 4. REPEAT PURCHASE BEHAVIOR & ORDER CADENCE (LAG Window + CASE Buckets)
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
        ROUND(SUM(total_amount), 2) AS customer_revenue,
        AVG(EXTRACT(EPOCH FROM (ordered_at - prev_ordered_at)) / 86400.0) AS avg_days_between_orders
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
    ROUND((SUM(customer_revenue) / NULLIF(SUM(SUM(customer_revenue)) OVER (), 0)) * 100.0, 2) AS revenue_share_pct,
    ROUND(COALESCE(AVG(avg_days_between_orders), 0), 1) AS avg_days_between_orders
FROM customer_cadence
GROUP BY
    CASE
        WHEN order_count >= 5 THEN '5+ Orders (Champion)'
        WHEN order_count BETWEEN 3 AND 4 THEN '3-4 Orders (Loyal)'
        WHEN order_count = 2 THEN '2 Orders (Repeat)'
        ELSE '1 Order (One-Time)'
    END
ORDER BY customer_count DESC;


-- 5. REGIONAL SALES PERFORMANCE & TOP CATEGORY PER REGION (ROW_NUMBER Partition)
WITH regional_totals AS (
    SELECT
        o.region,
        COUNT(DISTINCT o.id) AS total_orders,
        COUNT(DISTINCT o.customer_id) AS unique_customers,
        ROUND(SUM(o.total_amount), 2) AS total_revenue,
        ROUND(AVG(o.total_amount), 2) AS avg_order_value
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
    ROUND((rt.total_revenue / NULLIF(SUM(rt.total_revenue) OVER (), 0)) * 100.0, 2) AS revenue_share_pct,
    rc.category_name AS top_category
FROM regional_totals rt
LEFT JOIN regional_categories rc ON rc.region = rt.region AND rc.rn = 1
ORDER BY rt.total_revenue DESC;
