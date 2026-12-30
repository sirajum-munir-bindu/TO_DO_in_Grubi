# Migration Report: Scala Play → Groovy + Apache Grails 7.2.5

## Executive Summary

The backend for **Employee Task & Project Management (ETPM)** has been migrated from Scala 3.3.5 / Play Framework 3.0.12 (`backend/`) to **Groovy 4.0.33 / Apache Grails 7.2.5 / Spring Boot 3.5.16** (`grails-backend/`).

The original `backend/`, `frontend/`, and `docker-compose.yml` remain **completely untouched**.

---

## Verification Summary (All Actually Executed)

| Check | Result | Notes |
|---|---|---|
| `./gradlew cleanTest test --no-daemon` (final code) | **PASS** | **24 / 24** tests passed in 9s against live PostgreSQL 17 (`ApiEnvelopeAndErrorSpec`, `AuthCryptoSpec`, `DomainModelSpec`, `ValidationUtilSpec`, `ProjectApprovalSpec`, `ProjectMemberStatsSpec`, `PostgresTaskConcurrencySpec`) |
| `./gradlew bootJar -x test --no-daemon` | **PASS** | Built `employee-task-mgmt-grails-api.jar` (71 MB) |
| Live E2E HTTP suite (`/api/*`, RBAC 403 matrix, Valkey, errors) | **PASS** | **76 / 76** checks passed (`0` failed) across all **46 endpoints** |
| Live Valkey 8 verification | **PASS** | `/health/ready` reports `valkey: UP`; immediate `401 TOKEN_REVOKED` after logout; immediate `401 ACCOUNT_DEACTIVATED` after deactivation; `429 RATE_LIMIT_EXCEEDED` on auth brute-force |
| Concurrent `DOING` task race (HTTP & PostgreSQL) | **PASS** | Exactly `[200, 409]` via `SELECT ... FOR UPDATE` + partial unique index `uq_tasks_one_doing_per_project` |
| `docker compose -f docker-compose.yml -f docker-compose.grails.yml config` | **PASS** | Validated cleanly (`postgres`, `valkey`, `backend`, `frontend`, `waf`) |
| `docker build ./grails-backend` + containerized live run | **PASS** | Built multi-stage Temurin 21 image cleanly (with `.dockerignore` & standalone `HEALTHCHECK`); container reached `healthy` status with `postgresql: UP`, `valkey: UP`, `/api/openapi.yaml` `200`, and no `GroovyTemplateAutoConfiguration` warning |
| Full 5-container WAF stack (`scripts/test-waf.sh`) | **PASS** | Coraza WAF + Angular SPA + Grails 7 + PostgreSQL 17 + Valkey 8: WAF checks **4 / 4 passed**, SPA root `200`, `/health/ready` `UP` (PG + Valkey), login + `/api/auth/me` `200` through WAF |
| Route & OpenAPI parity audit | **PASS** | `Play routes: 46 | Grails routes: 46 | OpenAPI operations: 46 | Frontend paths: 29` — **0 missing, 0 extra** |
| Angular frontend build & Vitest suite | **PASS** | `ng build --configuration=development` OK (`2.43s`); `ng test --watch=false`: **5 files / 8 tests passed** |
| Temporary resource cleanup | **PASS** | Removed temp Postgres/Valkey/app/frontend/WAF containers, networks, test images, and `/tmp` scripts |

---

## Issues Found & Fixed During Live E2E Verification

1. **`SystemController.auditLogs()`**: Grails reserves `params.action` for the controller action name (`auditLogs`), masking `?action=...`. Switched to `request.getParameter(...)` for all audit-log query params.
2. **`UserRepository.permanentDelete()`**: PostgreSQL raised SQLSTATE `42P18` (`could not determine data type of parameter $1`) on `jsonb_build_object('deletedActorEmail', ?)`. Changed to `jsonb_build_object('deletedActorEmail', CAST(? AS text))`.
3. **`ErrorController.internalError()`**: Unsupported HTTP methods on mapped routes (e.g. `DELETE /api/auth/me`) threw `Invalid action name: index` as HTTP `500`. Updated `ErrorController` to return HTTP `405 METHOD_NOT_ALLOWED` with the standard JSON error envelope.

---

## Database Migration Safety Report

- **Schema Mode**: `hibernate.hbm2ddl.auto: none` and `dataSource.dbCreate: none` across all environments (`development`, `test`, `production`).
- **Destructive DDL**: **None**. Zero `DROP`, `TRUNCATE`, `ALTER`, or table recreation statements exist in `grails-backend/`.
- **GORM Domain Mappings**: All 13 tables mapped (`users`, `roles`, `permissions`, `user_roles`, `role_permissions`, `refresh_tokens`, `audit_logs`, `system_settings`, `projects`, `project_members`, `tasks`, `task_assignments`, `task_history`) including UUID PKs (`pg-uuid` / `uuid2`), composite PKs (`user_roles`, `role_permissions`, `project_members`), natural string PK (`system_settings.setting_key`), `JSONB` metadata (`audit_logs.metadata`), and `tasks.version` optimistic locking (`version false` on all other tables).
- **Preserved PostgreSQL Constraints & Concurrency**:
  - Partial unique index `uq_tasks_one_doing_per_project`
  - `SELECT id FROM projects WHERE id = CAST(? AS uuid) FOR UPDATE` and `tasks ... FOR UPDATE` inside Spring `TransactionTemplate`
  - `uq_users_email_lower`, `uq_task_primary_assignee`, `CHECK` constraints, foreign keys, and `set_updated_at()` triggers
- **Password Compatibility**: Uses `de.mkammerer:argon2-jvm:2.12` with matching defaults (`iterations=3`, `memoryKb=65536`, `parallelism=2`) so existing user accounts log in unchanged.

---

## API Compatibility Checklist (All 46 Endpoints Verified Live)

| # | Method | Path | Live Result |
|---|---|---|---|
| 1 | `GET` | `/health/live` | `200 { status: "UP" }` |
| 2 | `GET` | `/health/ready` | `200 { status: "UP", checks: { postgresql: "UP", valkey: "UP" } }` |
| 3 | `GET` | `/api/openapi.yaml` | `200` YAML (includes `/api/users/assignable-members`) |
| 4 | `GET` | `/api/docs` | `200` Swagger UI HTML |
| 5 | `POST` | `/api/auth/login` | `200` JWT + `HttpOnly`/`SameSite=Strict`/`Path=/api/auth` cookie + `429` rate limit |
| 6 | `POST` | `/api/auth/refresh` | `200` rotated cookie + `401 TOKEN_REUSE` on replay |
| 7 | `POST` | `/api/auth/logout` | `200 { loggedOut: true }` + clears cookie + Valkey `401 TOKEN_REVOKED` |
| 8 | `GET` | `/api/auth/me` | `200` profile + 25 permissions |
| 9 | `GET` | `/api/users/assignable-members` | `200` assignable employees & PMs |
| 10 | `GET` | `/api/users` | `200` paginated with `meta` + `403` for Employee |
| 11 | `POST` | `/api/users` | `201` + `409 EMAIL_ALREADY_EXISTS` + `403` Admin creating Admin |
| 12 | `GET` | `/api/users/:id` | `200` + `400 INVALID_UUID` + `403` Admin viewing Super Admin |
| 13 | `PUT` | `/api/users/:id` | `200` |
| 14 | `PATCH` | `/api/users/:id/roles` | `200` |
| 15 | `DELETE` | `/api/users/:id/permanent` | `200` (clean) + `409 USER_HAS_RECORDS` (referenced) + `403` non-SA |
| 16 | `DELETE` | `/api/users/:id` | `200` + immediate `401 ACCOUNT_DEACTIVATED` via Valkey |
| 17 | `GET` | `/api/roles` | `200` (4 system roles) |
| 18 | `POST` | `/api/roles` | `201` + `409 ROLE_EXISTS` + `403` PM |
| 19 | `PUT` | `/api/roles/:id` | `200` + `400 SUPER_ADMIN_IMMUTABLE` |
| 20 | `GET` | `/api/permissions` | `200` (25 permissions) |
| 21 | `GET` | `/api/projects` | `200` role-scoped + `401` unauthenticated |
| 22 | `POST` | `/api/projects` | `201 PENDING_APPROVAL` (PM) / `APPROVED` (Admin/SA) + `403` Employee |
| 23 | `GET` | `/api/projects/:id` | `200` + `403` unapproved project for Employee |
| 24 | `PUT` | `/api/projects/:id` | `200` |
| 25 | `DELETE` | `/api/projects/:id` | `200` cascades tasks/history/memberships |
| 26 | `PATCH` | `/api/projects/:id/manager` | `200` |
| 27 | `PATCH` | `/api/projects/:id/approve` | `200 APPROVED` + `403` PM |
| 28 | `PATCH` | `/api/projects/:id/reject` | `200 REJECTED` with `rejectionReason` |
| 29 | `GET` | `/api/projects/:id/members` | `200` |
| 30 | `POST` | `/api/projects/:id/members` | `201` (returns full updated member list) |
| 31 | `DELETE` | `/api/projects/:id/members/:userId` | `200 { removed: true, projectId, userId }` |
| 32 | `GET` | `/api/projects/:id/progress` | `200` |
| 33 | `GET` | `/api/projects/:id/member-stats` | `200` + `ProjectMemberStatsSpec` |
| 34 | `GET` | `/api/projects/:id/tasks` | `200` filtered |
| 35 | `POST` | `/api/projects/:id/tasks` | `201` + `403` Admin on PM project (preserved) |
| 36 | `GET` | `/api/tasks/:id` | `200` |
| 37 | `PUT` | `/api/tasks/:id` | `200` (`version` incremented) |
| 38 | `PATCH` | `/api/tasks/:id/status` | `200`/`409` race + `409 OPTIMISTIC_LOCK_CONFLICT` + `409 INVALID_STATUS_TRANSITION` + `403` other user's task |
| 39 | `GET` | `/api/tasks/:id/history` | `200` |
| 40 | `GET` | `/api/dashboard/super-admin` | `200` |
| 41 | `GET` | `/api/dashboard/admin` | `200` |
| 42 | `GET` | `/api/dashboard/manager` | `200` |
| 43 | `GET` | `/api/dashboard/employee` | `200` |
| 44 | `GET` | `/api/audit-logs` | `200` paginated + `?action=` filter verified + `403` Admin |
| 45 | `GET` | `/api/system/settings` | `200` + `403` PM |
| 46 | `PUT` | `/api/system/settings` | `200` upsert |

---

## Intentional Security Note & Cutover Instructions

- **Unknown `/api/*` paths when unauthenticated** return `401 UNAUTHORIZED` (Spring Security enforces auth before route matching to avoid leaking route existence). Authenticated requests to unknown paths return `404 NOT_FOUND`; unsupported methods on mapped paths return `405`.
- **Keep `backend/`** until you finish staging/production cutover, then archive or remove it whenever ready.
- **Cutover command**:
  ```bash
  docker compose -f docker-compose.yml -f docker-compose.grails.yml up --build backend
  ```
