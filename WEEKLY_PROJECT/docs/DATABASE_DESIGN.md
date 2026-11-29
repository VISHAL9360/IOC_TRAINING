# Database Design — Service Request Management System (SRMS)

## 1. Engine & Conventions

- **RDBMS**: MySQL 8.0+ (`InnoDB`, `utf8mb4_unicode_ci`)
- **Migrations**: Flyway (`database/migrations/` and mirrored in `backend/src/main/resources/db/migration/`)
- **Timestamps**: Stored as `DATETIME(6)` mapped to `java.time.LocalDateTime` in UTC/server time consistently.
- **Primary Keys**: Surrogate `BIGINT AUTO_INCREMENT`.
- **Natural / Business Unique Keys**: `users.email`, `service_requests.request_number`, `categories.name`, `sla_policies.priority`, `feedback.request_id`.

---

## 2. Core Tables

### 2.1 `users`
Stores all platform accounts (`ADMIN`, `SUPPORT_AGENT`, `CUSTOMER`).
- `account_status`: `ACTIVE`, `INACTIVE`, `LOCKED`
- `password`: BCrypt hash (never exposed via DTOs/JSON).
- Indexes: `uk_users_email`, `idx_users_role_status`.

### 2.2 `sla_policies`
Defines response and resolution SLA targets per priority level (`LOW`, `MEDIUM`, `HIGH`, `CRITICAL`).
- `response_time_minutes`: Target minutes until `first_response_at`.
- `resolution_time_minutes`: Target minutes until `resolved_at` (`sla_deadline = created_at + resolution_time_minutes`).
- `active`: Whether the policy is enabled.

### 2.3 `categories` & `subcategories`
Service taxonomy managed by Admins.
- `categories.default_sla_policy_id`: Optional default SLA policy associated with the category.
- `subcategories.category_id`: `ON DELETE CASCADE`, unique constraint on `(category_id, name)`.

### 2.4 `service_requests`
Central ticket entity.
- `request_number`: Auto-generated unique identifier formatted as `SR-YYYY-NNNNN` (e.g. `SR-2026-00001`).
- `status` workflow values: `NEW`, `OPEN`, `ASSIGNED`, `IN_PROGRESS`, `ON_HOLD`, `RESOLVED`, `CLOSED`, `ARCHIVED`.
- `priority`: `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`.
- `sla_deadline`: Calculated from `sla_policies` at creation and recalculated if priority changes while open.
- `response_sla_deadline`: Target timestamp for first agent response.
- `first_response_at`: Timestamp of first agent comment or status move to `IN_PROGRESS`.
- `escalated`: Flag set automatically by SLA monitor or admin action when approaching/exceeding SLA.
- Indexes: `uk_service_requests_number`, `idx_sr_status_priority`, `idx_sr_customer`, `idx_sr_agent`, `idx_sr_category`, `idx_sr_sla_deadline`, `idx_sr_created_at`.

### 2.5 `request_comments`
Public replies and staff-only internal notes.
- `internal_note`: `BOOLEAN` (`true` = visible only to `ADMIN` and `SUPPORT_AGENT`; filtered out at service/query layer for `CUSTOMER`).

### 2.6 `request_attachments`
Metadata for securely stored files uploaded to requests.
- Stores original `file_name`, UUID-prefixed `stored_file_name`, relative `file_path`, validated `content_type`, and `file_size` (enforced <= 10 MB).

### 2.7 `request_status_history`
Immutable audit trail of every workflow transition and assignment remark.

### 2.8 `notifications`
Persisted in-app notification records triggered on creation, assignment, status change, comments, approaching SLA, overdue SLA, resolution, and reopening.

### 2.9 `feedback`
Customer satisfaction rating (1–5) and optional comments submitted after a request reaches `RESOLVED` or `CLOSED`. Enforces one feedback entry per request (`uk_feedback_request`).

### 2.10 `audit_logs`
System-wide security and operational audit log (`USER_CREATED`, `ROLE_CHANGED`, `REQUEST_ASSIGNED`, `SLA_POLICY_UPDATED`, `REQUEST_ESCALATED`, etc.).

### 2.11 `refresh_tokens` & `password_reset_tokens`
SHA-256 hashed opaque tokens for HttpOnly cookie refresh token rotation and password reset workflows.

---

## 3. State Transition Rules

| Current Status | Allowed Next Statuses | Authorized Roles |
|---|---|---|
| `NEW` | `OPEN`, `ASSIGNED` | `ADMIN`, `SUPPORT_AGENT` (auto `OPEN` on triage or `ASSIGNED` on assign) |
| `OPEN` | `ASSIGNED`, `IN_PROGRESS`, `ON_HOLD`, `CLOSED` | `ADMIN`, `SUPPORT_AGENT` |
| `ASSIGNED` | `IN_PROGRESS`, `ON_HOLD`, `OPEN`, `RESOLVED` | `ADMIN`, assigned `SUPPORT_AGENT` |
| `IN_PROGRESS` | `ON_HOLD`, `RESOLVED`, `ASSIGNED` | `ADMIN`, assigned `SUPPORT_AGENT` |
| `ON_HOLD` | `IN_PROGRESS`, `RESOLVED`, `ASSIGNED` | `ADMIN`, assigned `SUPPORT_AGENT` |
| `RESOLVED` | `CLOSED`, `IN_PROGRESS` (via Reopen) | `ADMIN`, `SUPPORT_AGENT` (`CLOSED`); `CUSTOMER` owner / `ADMIN` (`IN_PROGRESS` reopen) |
| `CLOSED` | `ARCHIVED` | `ADMIN` |
| `ARCHIVED` | *(terminal)* | — |
