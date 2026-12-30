# Database ER Diagram & Migrations

Migrations live under `backend/conf/evolutions/default/` and are automatically applied by Play Evolutions on startup (`play.evolutions.autoApply = true`, `autoApplyDowns = false`):

- `1.sql` — `users`, `roles`, `permissions`, `user_roles`, `role_permissions`, `refresh_tokens`, `audit_logs`, `system_settings`, and `set_updated_at()` trigger function.
- `2.sql` — `projects`, `project_members`, `tasks`, `task_assignments`, `task_history`, check constraints, performance indexes, and partial unique indexes.
- `3.sql` — Idempotent seed of system roles (`SUPER_ADMIN`, `ADMIN`, `PROJECT_MANAGER`, `EMPLOYEE`), 24 granular permissions, role-permission mappings, and default `system_settings`.

## Key Design Decisions

1. **UUID Primary Keys** via `gen_random_uuid()` (`pgcrypto`).
2. **Many-to-Many Project Membership** via `project_members(project_id, user_id)` — never storing comma-separated employee IDs.
3. **Future-Ready Task Assignments** via `task_assignments(task_id, user_id, is_primary)` with partial unique index `uq_task_primary_assignee` enforcing one primary assignee in v1 while ready for multi-assignee later.
4. **Hard Single-`DOING` Task Guarantee:**
   ```sql
   CREATE UNIQUE INDEX uq_tasks_one_doing_per_project
     ON tasks (project_id)
     WHERE status = 'DOING';
   ```
5. **Non-Destructive Referential Integrity:** Key business foreign keys use `ON DELETE RESTRICT`. Users are soft-deactivated (`is_active = FALSE, deleted_at = NOW()`) and projects transition to `ARCHIVED`.
