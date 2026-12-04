# GlobeCart — Multi-Region E-Commerce System

A full-stack, medium-complexity **Multi-Region E-Commerce Platform** built with **React (Vite + Tailwind CSS + Recharts)**, **Spring Boot 3 (Java 17 + Spring Security + JWT + Flyway)**, and **MySQL 8**.

---

## Key Capabilities

- **Multi-Region & Multi-Currency Storefront**:
  - Live switching across regions (`US-EAST` `$ USD`, `EU-WEST` `€ EUR`, `AP-SOUTH` `₹ INR`, `AP-EAST` `¥ JPY`).
  - Automatic FX conversion from USD base price plus optional per-region `local_price_override` pricing.
  - Regional tax rates (`tax_rate_percent`), local shipping base fees, and fulfillment warehouse hubs (`WH-US-IAD`, `WH-EU-DUB`, `WH-AP-BOM`, `WH-AP-NRT`).
- **Regional Warehouse Inventory & Stock Integrity**:
  - Dedicated `regional_inventory` tracking stock quantity, reserved stock, and reorder thresholds per `(product, region)`.
  - Cross-region price & stock comparison matrix directly from the storefront.
  - Transactional stock deduction on checkout and automatic stock restoration + refund status on order cancellation.
- **Role-Based Access Control (RBAC & JWT)**:
  - Stateless JWT authentication with `ADMIN`, `REGIONAL_MANAGER`, and `CUSTOMER` roles.
  - Order fulfillment state machine (`PENDING → CONFIRMED → PACKED → SHIPPED → DELIVERED`, or `CANCELLED`) with `order_status_history` and `audit_logs`.
- **Operations & Analytics Dashboard**:
  - Recharts revenue comparison across regions (normalized to USD + local currency table), order status breakdown, and low-stock warehouse alerts.

---

## Project Structure

```text
Multi-Region E-Commerce System/
├── README.md
├── .gitignore
├── database/
│   └── schema.sql
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/multiregion/ecommerce/
│       │   ├── config/          # SecurityConfig, OpenApiConfig
│       │   ├── controller/      # Auth, Region, Catalog, Inventory, Cart, Order, Analytics
│       │   ├── dto/             # Java record DTOs
│       │   ├── entity/          # JPA entities matching MySQL schema
│       │   ├── enums/           # Role, OrderStatus, PaymentMethod, PaymentStatus, AccountStatus
│       │   ├── exception/       # GlobalExceptionHandler & business exceptions
│       │   ├── repository/      # Spring Data JPA repositories
│       │   ├── security/        # JwtService, JwtAuthenticationFilter, UserPrincipal
│       │   └── service/         # Pricing, Catalog, Inventory, Cart, Order, Analytics, Audit
│       ├── main/resources/
│       │   ├── application.yml
│       │   ├── application-test.yml
│       │   └── db/migration/    # Flyway V1__initial_schema.sql & V2__seed_data.sql
│       └── test/                # JUnit 5 + MockMvc integration & pricing unit tests
└── frontend/
    ├── package.json
    ├── vite.config.js
    └── src/
        ├── components/          # Navbar with live region switcher & toast banner
        ├── context/             # StoreContext (auth, active region, regional cart)
        ├── pages/               # Storefront, CartCheckout, Orders, Login, AdminOps
        ├── services/            # Axios client & API wrappers
        ├── utils/               # Currency & datetime formatters
        └── test/                # Vitest + React Testing Library tests
```

---

## Database Schema (MySQL 8 + Flyway)

Core tables managed by `V1__initial_schema.sql`:
- `users` — customer & staff accounts with `preferred_region_code` and `role`
- `regions` — regional currency, FX rate, tax %, base shipping, delivery SLA, warehouse hub
- `categories` & `products` — global catalog with `base_price_usd`
- `regional_inventory` — per-region stock, reorder thresholds, and optional `local_price_override`
- `cart_items` — persistent region-scoped shopping cart items
- `orders`, `order_items`, `order_status_history` — immutable regional pricing/FX snapshots and fulfillment timeline
- `audit_logs` — operational audit trail

---

## Setup & Running Locally

### Prerequisites
- **Java 17+** and **Maven 3.9+**
- **Node.js 18+** and **npm**
- **MySQL 8.0**

### 1. Configure Environment & Run Backend
By default, `backend/src/main/resources/application.yml` connects to `jdbc:mysql://localhost:3306/multiregion_ecommerce_db?createDatabaseIfNotExist=true` using `DB_USERNAME` (`root`) and `DB_PASSWORD` (empty unless overridden).

```bash
cd backend
# Set MySQL credentials if your local root user has a password:
# PowerShell: $env:DB_PASSWORD="your_mysql_password"
mvn spring-boot:run
```
Flyway automatically creates the schema (`V1`) and seeds 4 regions, 4 categories, 8 products, 32 regional inventory records, 5 users, and 4 sample orders (`V2`).

- Backend API: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`

### 2. Run Frontend
```bash
cd frontend
npm install
npm run dev
```
- Frontend App: `http://localhost:5173` (proxies `/api` requests to `http://localhost:8080`)

---

## Demo Accounts
All seeded accounts use password **`Password@123`**:

| Role | Email | Default Region |
|---|---|---|
| `ADMIN` | `admin@globecart.local` | `US-EAST` |
| `REGIONAL_MANAGER` | `manager.eu@globecart.local` | `EU-WEST` |
| `REGIONAL_MANAGER` | `manager.in@globecart.local` | `AP-SOUTH` |
| `CUSTOMER` | `customer@globecart.local` | `AP-SOUTH` |
| `CUSTOMER` | `alex.us@globecart.local` | `US-EAST` |

---

## Key REST API Endpoints

| Method | Endpoint | Access | Purpose |
|---|---|---|---|
| `POST` | `/api/auth/register` & `/api/auth/login` | Public | Register customer / issue JWT |
| `GET` | `/api/regions` | Public | List active regions & currency/tax rules |
| `POST`/`PUT` | `/api/regions` | `ADMIN` | Create or update region tax/FX/shipping |
| `GET` | `/api/products?regionCode=AP-SOUTH` | Public | Region-priced catalog + cross-region stock |
| `POST`/`PUT` | `/api/products` | Staff | Add/update products (auto-provisions inventory) |
| `GET`/`PUT` | `/api/inventory` | Staff | View low stock & update regional stock/overrides |
| `GET`/`POST`/`PUT`/`DELETE` | `/api/cart/**` | Authenticated | Region-scoped cart management |
| `POST` | `/api/orders/checkout` | Authenticated | Atomic stock deduction & regional order placement |
| `GET` | `/api/orders/my` & `/api/orders` | User / Staff | View customer or all regional orders |
| `PATCH` | `/api/orders/{id}/status` | Staff | Advance fulfillment state (`CONFIRMED`→`DELIVERED`) |
| `POST` | `/api/orders/{id}/cancel` | Owner | Cancel `PENDING`/`CONFIRMED` order & restore stock |
| `GET` | `/api/analytics/dashboard` | Staff | Global USD revenue, regional breakdown & alerts |

---

## Running Automated Tests

**Backend (JUnit 5 + MockMvc + H2 MySQL Mode):**
```bash
cd backend
mvn test
```

**Frontend (Vitest + React Testing Library + Vite Build):**
```bash
cd frontend
npm test
npm run build
```
