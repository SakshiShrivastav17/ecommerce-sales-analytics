-- ============================================================================
-- NovaCart — Analytical SQL Views for Sales & Customer Insights
-- ============================================================================

CREATE OR REPLACE VIEW v_order_sales_summary AS
SELECT
    o.id AS order_id,
    o.order_number,
    o.customer_id,
    u.full_name AS customer_name,
    u.email AS customer_email,
    o.region,
    o.shipping_city,
    o.status AS order_status,
    o.subtotal,
    o.discount_amount,
    o.tax_amount,
    o.total_amount,
    o.coupon_code,
    o.ordered_at,
    st.transaction_ref,
    st.payment_method,
    st.payment_status,
    COALESCE(SUM(oi.quantity), 0) AS total_units,
    COALESCE(SUM(oi.line_total - (oi.unit_cost * oi.quantity)), 0) AS gross_profit
FROM orders o
JOIN users u ON u.id = o.customer_id
LEFT JOIN sales_transactions st ON st.order_id = o.id
LEFT JOIN order_items oi ON oi.order_id = o.id
GROUP BY
    o.id, o.order_number, o.customer_id, u.full_name, u.email,
    o.region, o.shipping_city, o.status, o.subtotal, o.discount_amount,
    o.tax_amount, o.total_amount, o.coupon_code, o.ordered_at,
    st.transaction_ref, st.payment_method, st.payment_status;

CREATE OR REPLACE VIEW v_customer_ltv_metrics AS
SELECT
    u.id AS customer_id,
    u.full_name,
    u.email,
    u.region,
    u.city,
    COUNT(o.id) AS total_orders,
    COALESCE(SUM(o.total_amount), 0) AS lifetime_spend,
    COALESCE(AVG(o.total_amount), 0) AS avg_order_value,
    MIN(o.ordered_at) AS first_order_at,
    MAX(o.ordered_at) AS last_order_at,
    CASE
        WHEN COUNT(o.id) >= 5 OR COALESCE(SUM(o.total_amount), 0) >= 2000 THEN 'VIP'
        WHEN COUNT(o.id) >= 3 OR COALESCE(SUM(o.total_amount), 0) >= 800 THEN 'Loyal'
        WHEN COUNT(o.id) = 2 THEN 'Repeat'
        WHEN COUNT(o.id) = 1 THEN 'One-Time'
        ELSE 'Prospect'
    END AS customer_segment
FROM users u
LEFT JOIN orders o ON o.customer_id = u.id AND o.status <> 'CANCELLED'
WHERE u.role = 'CUSTOMER'
GROUP BY u.id, u.full_name, u.email, u.region, u.city;

CREATE OR REPLACE VIEW v_product_performance AS
SELECT
    p.id AS product_id,
    p.sku,
    p.name AS product_name,
    c.name AS category_name,
    p.unit_price,
    p.cost_price,
    p.stock_quantity,
    COALESCE(SUM(oi.quantity), 0) AS units_sold,
    COALESCE(SUM(oi.line_total), 0) AS gross_revenue,
    COALESCE(SUM(oi.line_total - (oi.unit_cost * oi.quantity)), 0) AS gross_profit
FROM products p
JOIN categories c ON c.id = p.category_id
LEFT JOIN order_items oi ON oi.product_id = p.id
LEFT JOIN orders o ON o.id = oi.order_id AND o.status <> 'CANCELLED'
GROUP BY p.id, p.sku, p.name, c.name, p.unit_price, p.cost_price, p.stock_quantity;
