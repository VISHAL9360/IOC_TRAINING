# Setup Guide — Enterprise SRMS

## Prerequisites

- **Java 17+**
- **Maven 3.9+** (or IDE Maven integration)
- **MySQL 8.0+**
- **Node.js 18+** and **npm 9+**

## 1. MySQL 8 Configuration

Start MySQL 8 and create a dedicated user or use your local credentials. Flyway automatically creates/migrates all tables (`V1__initial_schema.sql`) and development seed data (`V2__seed_data.sql`) on backend startup when `createDatabaseIfNotExist=true` is in `DB_URL`.

Recommended environment variables for `backend`:

```bash
DB_URL=jdbc:mysql://localhost:3306/srms_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
DB_USERNAME=root
DB_PASSWORD=your_mysql_password
JWT_SECRET=replace-with-a-strong-256-bit-secret-key-for-your-environment
CORS_ALLOWED_ORIGINS=http://localhost:5173
```

## 2. Run Backend (Spring Boot 3)

```bash
cd backend
mvn spring-boot:run
```

Backend starts at `http://localhost:8080`. Swagger UI is available at `http://localhost:8080/swagger-ui.html`.

## 3. Run Frontend (React + Vite)

```bash
cd frontend
npm install
npm run dev
```

Frontend starts at `http://localhost:5173` and proxies `/api/*` requests to `http://localhost:8080`.

## 4. Development Sample Accounts

All seeded development accounts use password `Password@123`:

| Role | Email | Password |
|---|---|---|
| `ADMIN` | `admin@srms.local` | `Password@123` |
| `SUPPORT_AGENT` | `agent1@srms.local` | `Password@123` |
| `SUPPORT_AGENT` | `agent2@srms.local` | `Password@123` |
| `CUSTOMER` | `customer1@srms.local` | `Password@123` |
| `CUSTOMER` | `customer2@srms.local` | `Password@123` |
