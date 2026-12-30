# System Architecture

```mermaid
flowchart LR
    Browser["Browser (Angular 22 SPA)"] -->|"HTTP/HTTPS :8080"| WAF["Coraza WAF Reverse Proxy\n(Caddy + coraza-caddy + OWASP CRS)"]
    WAF -->|"Static SPA (/)"| FE["Nginx + Angular Build"]
    WAF -->|"/api/* & /health/*"| BE["Play Framework 3.0.12 API\n(Scala 3.3.5, Pekko HTTP, Guice DI)"]
    BE -->|"JDBC / HikariCP"| PG[("PostgreSQL 17\nSource of Truth")]
    BE -->|"Lettuce RESP"| VK[("Valkey 8\nCache & Revocation")]
```

## Backend Layering (`backend/app/`)

- `controllers/` — Thin HTTP controllers handling parsing, authentication actions, and JSON envelopes.
- `services/` — Business logic, authorization checks, audit recording, and cache invalidation.
- `repositories/` — Parameterized Anorm SQL queries, transactions, and row-level locking (`SELECT ... FOR UPDATE`).
- `models/` — Scala 3 domain enums (`ProjectStatus`, `TaskStatus`, `TaskPriority`), RBAC constants, and entities.
- `dtos/` — Play JSON readers/writers and consistent `{ data, meta }` / `{ error }` envelopes.
- `auth/` — Argon2id `PasswordHasher`, `JwtService`, `RateLimiter`, and `AuthAction`.
- `cache/` — `ValkeyCacheService` with graceful fallback and `CacheKeys`.
- `errors/` — `AppException` hierarchy and `GlobalErrorHandler` mapping PostgreSQL SQLSTATE codes.
- `filters/` — `RequestIdFilter` propagating `X-Request-Id`.
- `config/` — `AppConfig`, `ValidationUtil`, `DatabaseExecutionContext`, `BootstrapSeeder`, `AppModule`.

## Frontend Layering (`frontend/src/app/`)

- `core/` — `AuthService`, `authInterceptor`, `authGuard`/`guestGuard`/`roleGuard`, `ToastService`.
- `shared/` — `ToastContainerComponent`, `ConfirmDialogComponent`.
- `models/` — TypeScript interfaces mirroring backend API DTOs.
- `services/` — Typed HTTP services (`DashboardApiService`, `UserApiService`, `RoleApiService`, `ProjectApiService`, `TaskApiService`, `SystemApiService`).
- `layouts/` — Responsive `AppShellLayoutComponent` with role-filtered sidebar & mobile drawer.
- `features/` — Lazy-loaded routes for Auth, 4 Role Dashboards, Users, Roles, Audit/Settings, Projects, Project Detail, and Angular CDK Kanban Board.

## REST API Contract

See [backend/conf/openapi.yaml](../backend/conf/openapi.yaml) or open `/api/docs` when running the backend (`ENABLE_API_DOCS=true`).
