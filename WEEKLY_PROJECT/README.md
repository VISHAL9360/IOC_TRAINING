# Enterprise Service Request Management System (SRMS)

A full-stack, role-based Service Request Management System built with **React (Vite + Tailwind CSS + Recharts)**, **Spring Boot 3 (Java 17 + Spring Security + JWT + Flyway)**, and **MySQL 8**.

## Key Capabilities

- **Role-Based Access Control (RBAC)**: Strict backend & frontend enforcement for `ADMIN`, `SUPPORT_AGENT`, and `CUSTOMER`.
- **JWT + HttpOnly Refresh Token Auth**: Short-lived Bearer access tokens, rotating HttpOnly refresh cookies, CSRF protection header, and forgot/reset password flow.
- **Service Request Lifecycle**: Validated state machine (`NEW → OPEN → ASSIGNED → IN_PROGRESS ↔ ON_HOLD → RESOLVED → CLOSED → ARCHIVED`), auto-generated request numbers (`SR-YYYY-NNNNN`), and configurable reopen window.
- **SLA Management & Scheduler**: Priority & category SLA policies, live SLA countdowns, automatic approaching/overdue notifications, and auto-escalation.
- **Collaboration & Audit**: Public comments, staff-only internal notes, secure multipart attachments (up to 10 MB), status timeline, customer satisfaction ratings, and immutable audit logs.
- **Dashboards, Analytics & Export**: Role-tailored dashboards with Recharts visualizations, multi-criteria filtering, pagination, sorting, and CSV exports.

## Project Structure

- `backend/` — Spring Boot 3 REST API (`com.srms`), Flyway migrations, JUnit 5 + MockMvc integration tests
- `frontend/` — React + Vite + Tailwind CSS + shadcn/ui-style primitives + Vitest / React Testing Library tests
- `database/` — MySQL 8 Flyway SQL migrations and Mermaid ER diagram (`database/er-diagram/ER_DIAGRAM.md`)
- `docs/` — [API_DOCUMENTATION.md](docs/API_DOCUMENTATION.md), [DATABASE_DESIGN.md](docs/DATABASE_DESIGN.md), [SETUP_GUIDE.md](docs/SETUP_GUIDE.md)

## Quick Start

See [docs/SETUP_GUIDE.md](docs/SETUP_GUIDE.md) for MySQL configuration, environment variables, backend/frontend startup commands, and sample development accounts.
