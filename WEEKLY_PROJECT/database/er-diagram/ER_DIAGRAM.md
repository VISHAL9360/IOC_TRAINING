# Service Request Management System (SRMS) — Entity-Relationship Diagram

## Overview

The SRMS relational database runs on **MySQL 8** and is managed via **Flyway** migrations. It enforces strict referential integrity, unique business identifiers (`users.email`, `service_requests.request_number`), indexed query paths for pagination and SLA monitoring, and full auditability.

## ER Diagram (Mermaid)

```mermaid
erDiagram
    USERS ||--o{ SERVICE_REQUESTS : "submits (customer_id)"
    USERS ||--o{ SERVICE_REQUESTS : "assigned to (assigned_agent_id)"
    USERS ||--o{ REQUEST_COMMENTS : "authors (user_id)"
    USERS ||--o{ REQUEST_ATTACHMENTS : "uploads (uploaded_by)"
    USERS ||--o{ REQUEST_STATUS_HISTORY : "changes (changed_by)"
    USERS ||--o{ NOTIFICATIONS : "receives (user_id)"
    USERS ||--o{ FEEDBACK : "submits (customer_id)"
    USERS ||--o{ AUDIT_LOGS : "performs (user_id)"
    USERS ||--o{ REFRESH_TOKENS : "owns (user_id)"
    USERS ||--o{ PASSWORD_RESET_TOKENS : "requests (user_id)"

    SLA_POLICIES ||--o{ CATEGORIES : "default policy (default_sla_policy_id)"
    CATEGORIES ||--o{ SUBCATEGORIES : "contains (category_id)"
    CATEGORIES ||--o{ SERVICE_REQUESTS : "classifies (category_id)"
    SUBCATEGORIES ||--o{ SERVICE_REQUESTS : "refines (subcategory_id)"

    SERVICE_REQUESTS ||--o{ REQUEST_COMMENTS : "has (request_id)"
    SERVICE_REQUESTS ||--o{ REQUEST_ATTACHMENTS : "has (request_id)"
    SERVICE_REQUESTS ||--o{ REQUEST_STATUS_HISTORY : "tracks (request_id)"
    SERVICE_REQUESTS ||--o| FEEDBACK : "receives (request_id)"
    SERVICE_REQUESTS ||--o{ NOTIFICATIONS : "triggers (related_request_id)"

    USERS {
        bigint id PK
        varchar full_name
        varchar email UK
        varchar password
        varchar phone
        varchar role
        varchar account_status
        datetime created_at
        datetime updated_at
    }

    SLA_POLICIES {
        bigint id PK
        varchar priority UK
        int response_time_minutes
        int resolution_time_minutes
        boolean active
        datetime created_at
        datetime updated_at
    }

    CATEGORIES {
        bigint id PK
        varchar name UK
        text description
        boolean active
        bigint default_sla_policy_id FK
        datetime created_at
        datetime updated_at
    }

    SUBCATEGORIES {
        bigint id PK
        bigint category_id FK
        varchar name
        text description
        boolean active
        datetime created_at
    }

    SERVICE_REQUESTS {
        bigint id PK
        varchar request_number UK
        varchar title
        text description
        bigint customer_id FK
        bigint assigned_agent_id FK
        bigint category_id FK
        bigint subcategory_id FK
        varchar priority
        varchar status
        varchar location
        text additional_info
        text resolution_notes
        int reopen_count
        boolean escalated
        datetime sla_deadline
        datetime response_sla_deadline
        datetime first_response_at
        datetime resolved_at
        datetime closed_at
        datetime created_at
        datetime updated_at
    }

    REQUEST_COMMENTS {
        bigint id PK
        bigint request_id FK
        bigint user_id FK
        text comment
        boolean internal_note
        datetime created_at
    }

    REQUEST_ATTACHMENTS {
        bigint id PK
        bigint request_id FK
        bigint uploaded_by FK
        varchar file_name
        varchar stored_file_name
        varchar file_path
        varchar content_type
        bigint file_size
        datetime created_at
    }

    REQUEST_STATUS_HISTORY {
        bigint id PK
        bigint request_id FK
        varchar old_status
        varchar new_status
        bigint changed_by FK
        varchar remarks
        datetime changed_at
    }

    NOTIFICATIONS {
        bigint id PK
        bigint user_id FK
        varchar title
        text message
        varchar notification_type
        bigint related_request_id FK
        boolean is_read
        datetime created_at
    }

    FEEDBACK {
        bigint id PK
        bigint request_id FK
        bigint customer_id FK
        int rating
        text comments
        datetime created_at
    }

    AUDIT_LOGS {
        bigint id PK
        bigint user_id FK
        varchar action
        varchar entity_type
        bigint entity_id
        text details
        datetime created_at
    }

    REFRESH_TOKENS {
        bigint id PK
        bigint user_id FK
        varchar token_hash UK
        datetime expires_at
        boolean revoked
        datetime created_at
    }

    PASSWORD_RESET_TOKENS {
        bigint id PK
        bigint user_id FK
        varchar token_hash UK
        datetime expires_at
        boolean used
        datetime created_at
    }
```

## Relationship Summary

| Parent Table | Child Table | Foreign Key | Cardinality | Delete Rule |
|---|---|---|---|---|
| `users` | `service_requests` | `customer_id` | 1 : N | `RESTRICT` (preserve request history) |
| `users` | `service_requests` | `assigned_agent_id` | 1 : N (nullable) | `SET NULL` |
| `categories` | `service_requests` | `category_id` | 1 : N | `RESTRICT` |
| `subcategories` | `service_requests` | `subcategory_id` | 1 : N (nullable) | `SET NULL` |
| `sla_policies` | `categories` | `default_sla_policy_id` | 1 : N (nullable) | `SET NULL` |
| `categories` | `subcategories` | `category_id` | 1 : N | `CASCADE` |
| `service_requests` | `request_comments` | `request_id` | 1 : N | `CASCADE` |
| `users` | `request_comments` | `user_id` | 1 : N | `RESTRICT` |
| `service_requests` | `request_attachments` | `request_id` | 1 : N | `CASCADE` |
| `users` | `request_attachments` | `uploaded_by` | 1 : N | `RESTRICT` |
| `service_requests` | `request_status_history` | `request_id` | 1 : N | `CASCADE` |
| `users` | `request_status_history` | `changed_by` | 1 : N | `RESTRICT` |
| `users` | `notifications` | `user_id` | 1 : N | `CASCADE` |
| `service_requests` | `notifications` | `related_request_id` | 1 : N (nullable) | `SET NULL` |
| `service_requests` | `feedback` | `request_id` | 1 : 1 (`UNIQUE`) | `CASCADE` |
| `users` | `feedback` | `customer_id` | 1 : N | `RESTRICT` |
| `users` | `audit_logs` | `user_id` | 1 : N (nullable) | `SET NULL` |
| `users` | `refresh_tokens` | `user_id` | 1 : N | `CASCADE` |
| `users` | `password_reset_tokens` | `user_id` | 1 : N | `CASCADE` |
