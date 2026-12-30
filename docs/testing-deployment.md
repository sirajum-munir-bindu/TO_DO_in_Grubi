# Testing & Deployment Guide

## 1. Backend Tests (Scala / Play)

```bash
cd backend
sbt test
```

Includes:
- `DomainModelSpec` — Task status transitions & RBAC permission checks
- `AuthCryptoSpec` — Argon2id hashing/verification, JWT signing/tamper rejection, refresh token SHA-256
- `ValidationUtilSpec` — Email, password complexity, date ranges, pagination clamping
- `PostgresTaskConcurrencySpec` — Live PostgreSQL sequential + concurrent race test (automatically runs when `TEST_DATABASE_URL` is exported!)

Run the live PostgreSQL concurrency suite against a migrated DB:
```bash
TEST_DATABASE_URL=jdbc:postgresql://localhost:5432/task_mgmt \
TEST_DATABASE_USER=task_mgmt_user \
TEST_DATABASE_PASSWORD=your_password \
sbt "testOnly PostgresTaskConcurrencySpec"
```

## 2. Frontend Tests (Angular / Vitest)

```bash
cd frontend
npm run build
npx ng test --watch=false
```

Includes:
- `auth.service.spec.ts` — Login token storage and role-based dashboard routing
- `kanban-board.component.spec.ts` — Single-`DOING` guardrail and HTTP 409 Conflict board re-sync
- `app.spec.ts` — Root component creation

## 3. End-to-End Concurrency & WAF Scripts

```bash
# Controlled WAF probe (SQLi, XSS, path traversal)
./scripts/test-waf.sh http://localhost:8080

# Simultaneous PATCH /api/tasks/:id/status=DOING test
BASE_URL=http://localhost:8080 TOKEN_A=... TOKEN_B=... TASK_1_ID=... TASK_2_ID=... ./scripts/verify-concurrency.sh
```

## 4. Production Deployment Checklist

- Replace **every** `CHANGE_ME_*` value in `.env` with cryptographically strong secrets.
- Set `APP_ENV=production`, `COOKIE_SECURE=true`, and terminate TLS in front of Coraza (or enable Caddy `auto_https` with your domain).
- Restrict `CORS_ALLOWED_ORIGINS` to your exact HTTPS frontend origin.
- Set `ENABLE_API_DOCS=false` if Swagger UI should not be publicly accessible.
- Keep `CORAZA_SECRULEENGINE=On` and monitor `/var/log/coraza/audit.log` and `audit_logs`.
- Configure automated PostgreSQL backups (`pg_dump` / WAL archiving).
