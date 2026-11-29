# SRMS REST API Documentation

Interactive OpenAPI / Swagger UI is available when the backend is running at:
- **Swagger UI**: `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON**: `http://localhost:8080/v3/api-docs`

## Authentication & Token Architecture

- **Access Token**: Short-lived JWT (`Authorization: Bearer <token>`, default 15 min) held in memory on the frontend.
- **Refresh Token**: Opaque 48-byte token stored SHA-256 hashed in `refresh_tokens` and issued via an `HttpOnly`, `SameSite=Lax` (configurable `Secure`) cookie `srms_refresh_token` scoped to `/api/auth`.
- **CSRF Strategy**: Refresh calls (`POST /api/auth/refresh`) require the `X-Requested-With: XMLHttpRequest` header alongside `SameSite` cookie semantics. State-changing `/api/**` calls authenticate via the `Authorization: Bearer` header rather than cookies.

## Endpoints

### Authentication (`/api/auth`)
- `POST /api/auth/register` — Register customer account (returns JWT + sets refresh cookie)
- `POST /api/auth/login` — Authenticate and issue JWT + refresh cookie
- `POST /api/auth/refresh` — Rotate refresh cookie and return fresh JWT
- `POST /api/auth/logout` — Revoke refresh token and clear cookie
- `POST /api/auth/forgot-password` — Generate 30-minute password reset token
- `POST /api/auth/reset-password` — Reset password using reset token
- `GET /api/auth/me` — Fetch current authenticated user summary

### Service Requests (`/api/requests`)
- `POST /api/requests` — Create request (`SR-YYYY-NNNNN`), calculate SLA deadline, persist history & notifications
- `GET /api/requests` — Search/filter/sort/paginate (`search`, `status`, `priority`, `categoryId`, `assignedAgentId`, `fromDate`, `toDate`, `overdueOnly`, `page`, `size`, `sortBy`, `sortDir`)
- `GET /api/requests/export` — Export filtered requests as CSV
- `GET /api/requests/{id}` — Full detail view (internal notes excluded for `CUSTOMER`)
- `PUT /api/requests/{id}` — Update core request fields (`CUSTOMER` owner or `ADMIN`)
- `DELETE /api/requests/{id}` — Archive request (`ADMIN` only)
- `PATCH /api/requests/{id}/status` — Validated workflow status transition (`ADMIN`, assigned `SUPPORT_AGENT`)
- `PATCH /api/requests/{id}/assign` — Assign agent (`ADMIN`) or self-claim unassigned request (`SUPPORT_AGENT`)
- `PATCH /api/requests/{id}/priority` — Update priority and recalculate SLA deadline (`ADMIN`, assigned `SUPPORT_AGENT`)
- `PATCH /api/requests/{id}/escalate` — Escalate ticket (`ADMIN`)
- `POST /api/requests/{id}/comments` — Add public comment or staff-only `internalNote`
- `POST /api/requests/{id}/attachments` — Multipart file upload (max 10 MB, extension-validated)
- `GET /api/requests/{id}/attachments/{attachmentId}` — Authenticated file download
- `POST /api/requests/{id}/resolve` — Mark `RESOLVED` with resolution notes (`ADMIN`, assigned `SUPPORT_AGENT`)
- `POST /api/requests/{id}/reopen` — Reopen eligible `RESOLVED` request (`CUSTOMER` owner or `ADMIN`)
- `POST /api/requests/{id}/feedback` — Submit 1–5 rating and comments after resolution (`CUSTOMER` owner)

### Users, Categories, SLA Policies, Dashboards, Notifications, Reports & Audit Logs
- `GET/POST /api/users`, `GET/PUT /api/users/{id}`, `PATCH /api/users/{id}/status`, `GET /api/users/{id}/activity`, `GET /api/users/agents`
- `GET/POST /api/categories`, `PUT/DELETE /api/categories/{id}`, `POST /api/categories/{id}/subcategories`
- `GET /api/sla-policies`, `PUT /api/sla-policies/{id}`
- `GET /api/dashboard/admin`, `GET /api/dashboard/agent`, `GET /api/dashboard/customer`
- `GET /api/notifications`, `PATCH /api/notifications/{id}/read`, `PATCH /api/notifications/read-all`
- `GET /api/reports/requests`, `GET /api/reports/sla`, `GET /api/reports/agents`, `GET /api/reports/export`
- `GET /api/audit-logs`
