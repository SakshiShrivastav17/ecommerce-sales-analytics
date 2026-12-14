# NovaCart — E-Commerce Storefront & PostgreSQL Sales & Customer Analytics

A full-stack **E-Commerce Website & Business Intelligence Analytics Platform** engineered to showcase relational **PostgreSQL** modeling, advanced **SQL analytics** (**JOINs, aggregations, CTEs, subqueries, CASE statements, and window functions**), **Excel (`.xlsx`) multi-sheet workbook reporting**, and a complete **Java 21 / Spring Boot 3.4 + React 18 / Tailwind CSS v4** storefront.

---

## Key Capabilities

### 1. Full-Stack E-Commerce Storefront
- **Product Discovery & Catalog**: Category filtering (`Electronics`, `Fashion`, `Home & Living`, `Fitness & Gear`, `Accessories`), search by name/SKU/description, sorting (`Featured`, `Best Selling`, `Price`, `Top Rated`), stock indicators, product detail modal, and verified customer reviews.
- **Shopping Cart, Coupons & Checkout**: Persistent cart, promo code validation (`WELCOME10`, `SAVE15`, `VIP20`), regional shipping capture (`North`, `South`, `East`, `West`, `Central`), payment method selection (`UPI`, `CARD`, `NET_BANKING`, `WALLET`), and atomic `@Transactional` checkout that records `orders`, `order_items`, and `sales_transactions` while decrementing inventory.
- **Customer Portal**: JWT-authenticated login/registration, order history with live fulfillment status (`CONFIRMED` → `SHIPPED` → `DELIVERED`), transaction receipts, 1-click **Buy Again**, and saved Wishlist.
- **Admin Console**: Add catalog products and manage order fulfillment statuses.

### 2. PostgreSQL Sales & Customer Analytics (Resume-Aligned BI Suite)
All business insights are executed via native SQL (`SqlAnalyticsRepository.java`) and documented in [`sql/analytics_queries.sql`](sql/analytics_queries.sql):
- **Monthly Revenue Trends**: CTE + `LAG()` window function for Month-over-Month (MoM) growth % and `SUM() OVER (ORDER BY ...)` running cumulative revenue.
- **Top-Performing Products**: Multi-table `JOIN` + CTE + `DENSE_RANK() OVER` + `CASE` margin tiering (`High Margin`, `Healthy Margin`, `Standard Margin`) + revenue share %.
- **High-Value Customers**: CTE + scalar subquery benchmark (`Above/Below Average LTV`) + `CASE` segmentation (`VIP`, `Loyal`, `Repeat`, `One-Time`) + `RANK() OVER`.
- **Repeat Purchase Behavior**: Chained CTEs + `LAG(ordered_at) OVER (PARTITION BY customer_id ...)` to compute inter-purchase cadence in days and buyer frequency buckets.
- **Regional Sales Performance**: Multiple CTEs + `ROW_NUMBER() OVER (PARTITION BY region ...)` to surface regional revenue, AOV, customer count, and each region's #1 category.
- **Multi-Sheet Excel (`.xlsx`) & CSV Export**: Apache POI generates a formatted 6-sheet Excel workbook (`Executive Summary`, `Monthly Revenue Trends`, `Top Products`, `High-Value Customers`, `Repeat Purchase Behavior`, `Regional Performance`).

---

## Architecture & Relational Schema

```mermaid
erDiagram
    USERS ||--o{ ORDERS : places
    CATEGORIES ||--o{ PRODUCTS : groups
    ORDERS ||--|{ ORDER_ITEMS : contains
    PRODUCTS ||--o{ ORDER_ITEMS : ordered_in
    ORDERS ||--|| SALES_TRANSACTIONS : settles
    USERS ||--o{ REVIEWS : writes
    PRODUCTS ||--o{ REVIEWS : receives
    USERS ||--o{ WISHLISTS : saves
    PRODUCTS ||--o{ WISHLISTS : bookmarked_in
```

---

## Project Structure

```text
ecommerce-sales-analytics/
├── .github/workflows/ci.yml        # GitHub Actions CI (Maven test + Vite build)
├── docker-compose.yml              # PostgreSQL 16 container setup
├── sql/
│   ├── schema.sql                  # Standalone PostgreSQL 16 3NF DDL
│   └── analytics_queries.sql       # CTEs, window functions, CASE & subquery portfolio
├── backend/
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/novacart/
│       │   ├── controller/         # REST API endpoints (/api/*)
│       │   ├── domain/             # JPA entities & enums
│       │   ├── dto/                # Java 21 record DTOs
│       │   ├── repository/         # JPA + JdbcTemplate SqlAnalyticsRepository
│       │   ├── security/           # JWT filter & Spring Security RBAC
│       │   └── service/            # OrderService, AnalyticsService, ExcelExportService, DataSeeder
│       └── resources/db/migration/ # Flyway SQL migrations (V1..V3)
└── frontend/
    ├── package.json
    └── src/
        ├── api/client.js           # Axios JWT client
        ├── context/                # AuthContext & CartContext
        └── pages/                  # Storefront, CartCheckout, Orders, Wishlist, Analytics BI, Admin
```

---

## Running Locally

### Option 1: Zero-Config Dev Mode (H2 in PostgreSQL Compatibility Mode)

**Backend:**
```bash
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```
*(On Windows PowerShell: `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"`)*

- API Base URL: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- H2 SQL Console: `http://localhost:8080/h2-console`

**Frontend:**
```bash
cd frontend
npm install
npm run dev
```
- UI URL: `http://localhost:5173`

### Option 2: PostgreSQL 16 via Docker Compose

```bash
docker compose up -d
cd backend
./mvnw spring-boot:run
```

---

## Demo Accounts (`Password123!`)

| Role | Email | Capabilities |
| :--- | :--- | :--- |
| **ADMIN** | `admin@novacart.dev` | SQL Analytics BI Dashboard, Excel `.xlsx` Export, Product & Order Admin |
| **CUSTOMER** | `ananya@novacart.dev` | VIP repeat buyer — Storefront, Checkout, Order History, Reviews, Wishlist |

---

## Running Tests & Production Build

```bash
# Backend integration & SQL analytics tests
cd backend
./mvnw test

# Frontend production bundle
cd ../frontend
npm run build
```
