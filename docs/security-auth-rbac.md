# Authentication, Authorization & RBAC

## Authentication Flow

1. **Password Hashing:** Argon2id (`de.mkammerer:argon2-jvm`, memory 64 MiB, 3 iterations, parallelism 2 in default config; reduced in test config only).
2. **Login (`POST /api/auth/login`):**
   - Rate-limited per client IP (`AUTH_RATE_LIMIT_PER_MINUTE`, backed by Valkey with in-memory fallback).
   - Issues a short-lived signed JWT access token (default 15 minutes) in the JSON response body (`accessToken`, held in memory by Angular — **never** stored in `localStorage`).
   - Issues an opaque 48-byte random refresh token stored SHA-256 hashed in `refresh_tokens` and returned as an `HttpOnly; SameSite=Strict` cookie scoped to `/api/auth`.
3. **Rotation & Reuse Detection (`POST /api/auth/refresh`):**
   - Every refresh rotates to a new token row linked by `family_id`.
   - Replaying an already-revoked refresh token immediately revokes the entire `family_id` and records `AUTH_REFRESH_REUSE_DETECTED` in `audit_logs`.
4. **Logout (`POST /api/auth/logout`):**
   - Revokes the refresh token family in PostgreSQL and records the access token `jti` in Valkey (`token:revoked:{jti}`) until its natural expiry.

## RBAC & Resource-Level Authorization

Every protected endpoint passes through `AuthAction` (JWT validation + Valkey revocation check + cached active status & permissions) and resource ownership checks inside services:

- **Super Admin:** Unrestricted system access, manages Admin accounts, roles, permissions, system settings, and audit logs.
- **Admin:** Manages Employees and Project Managers, creates projects, assigns PMs, views organizational projects and progress. Cannot modify Super Admin/Admin accounts or role definitions.
- **Project Manager:** Creates projects (auto-assigned as manager), manages members, tasks, deadlines, priorities, and reopens `DONE` → `TODO` tasks on their own assigned projects only.
- **Employee:** Views assigned projects and teammates' active tasks on the Kanban board; can only transition status (`TODO` ↔ `DOING` → `DONE`) on tasks assigned to themselves.
