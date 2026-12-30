# Valkey Caching Strategy

Valkey 8 is used strictly as a performance & ephemeral-state layer. **PostgreSQL is always the source of truth.**

## Key Patterns, TTLs & Invalidation

| Key Pattern | Value | TTL | Invalidated On |
| --- | --- | --- | --- |
| `perm:user:{userId}` | Effective roles, permissions, `isActive` | 300s | Role assignment, role update, user update/deactivation |
| `token:revoked:{jti}` | `"1"` | Access token TTL (≤900s) | Logout |
| `proj:summary:{projectId}` | Serialized project summary | 120s | Project update, member/task mutation |
| `proj:members:{projectId}` | Serialized project member list | 300s | Member add/remove |
| `dash:super_admin` | Super Admin KPI JSON | 60s | User/project/task mutations |
| `dash:admin` | Admin KPI JSON | 60s | User/project/task mutations |
| `dash:manager:{userId}` | PM KPI JSON | 60s | Mutations on PM's projects/tasks |
| `dash:employee:{userId}` | Employee KPI JSON | 60s | Assignment/status changes affecting employee |
| `ratelimit:auth:{ip}:{minute}` | Request count | 65s | Natural expiry |

## Graceful Degradation

All Valkey calls run with a short command timeout (`150ms`) wrapped in `Try`. If Valkey is down or unreachable:
- Read misses transparently fall back to PostgreSQL.
- Rate limiter falls back to a bounded in-memory counter.
- `/health/ready` reports `"valkey": "DEGRADED"` while staying HTTP 200 as long as PostgreSQL is healthy.
