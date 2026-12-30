-- Projects, Project Members (M:N), Tasks, Task Assignments (future-ready M:N), Task History

# --- !Ups

CREATE TABLE projects (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name        VARCHAR(180) NOT NULL,
  description TEXT NOT NULL DEFAULT '',
  start_date  DATE,
  end_date    DATE,
  manager_id  UUID REFERENCES users(id) ON DELETE RESTRICT,
  status      VARCHAR(24) NOT NULL DEFAULT 'PLANNING',
  created_by  UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
  created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  archived_at TIMESTAMPTZ,
  CONSTRAINT chk_projects_status
    CHECK (status IN ('PLANNING', 'ACTIVE', 'ON_HOLD', 'COMPLETED', 'ARCHIVED')),
  CONSTRAINT chk_projects_dates
    CHECK (end_date IS NULL OR start_date IS NULL OR end_date >= start_date)
);

CREATE INDEX idx_projects_manager_id ON projects (manager_id);
CREATE INDEX idx_projects_status ON projects (status);
CREATE INDEX idx_projects_created_at ON projects (created_at DESC);

CREATE TRIGGER trg_projects_updated_at
  BEFORE UPDATE ON projects
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- Junction table for many-to-many relationship between projects and employees
CREATE TABLE project_members (
  project_id UUID NOT NULL REFERENCES projects(id) ON DELETE RESTRICT,
  user_id    UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
  added_by   UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
  joined_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  PRIMARY KEY (project_id, user_id)
);

CREATE INDEX idx_project_members_user_id ON project_members (user_id, project_id);

CREATE TABLE tasks (
  id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  project_id   UUID NOT NULL REFERENCES projects(id) ON DELETE RESTRICT,
  title        VARCHAR(200) NOT NULL,
  description  TEXT NOT NULL DEFAULT '',
  created_by   UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
  priority     VARCHAR(16) NOT NULL DEFAULT 'MEDIUM',
  status       VARCHAR(16) NOT NULL DEFAULT 'TODO',
  start_date   DATE,
  due_date     DATE,
  completed_at TIMESTAMPTZ,
  version      INTEGER NOT NULL DEFAULT 1,
  created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  CONSTRAINT chk_tasks_priority
    CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT')),
  CONSTRAINT chk_tasks_status
    CHECK (status IN ('TODO', 'DOING', 'DONE')),
  CONSTRAINT chk_tasks_dates
    CHECK (due_date IS NULL OR start_date IS NULL OR due_date >= start_date),
  CONSTRAINT chk_tasks_version_positive
    CHECK (version >= 1)
);

-- CRITICAL BUSINESS RULE:
-- Enforce at PostgreSQL level that at most ONE task per project can have status = 'DOING'
CREATE UNIQUE INDEX uq_tasks_one_doing_per_project
  ON tasks (project_id)
  WHERE status = 'DOING';

CREATE INDEX idx_tasks_project_status ON tasks (project_id, status);
CREATE INDEX idx_tasks_project_due_date ON tasks (project_id, due_date);
CREATE INDEX idx_tasks_created_by ON tasks (created_by);
CREATE INDEX idx_tasks_created_at ON tasks (created_at DESC);

CREATE TRIGGER trg_tasks_updated_at
  BEFORE UPDATE ON tasks
  FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- Future-ready assignment table (single primary assignee enforced in v1, supports multiple later)
CREATE TABLE task_assignments (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  task_id     UUID NOT NULL REFERENCES tasks(id) ON DELETE RESTRICT,
  user_id     UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
  is_primary  BOOLEAN NOT NULL DEFAULT TRUE,
  assigned_by UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
  assigned_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  CONSTRAINT uq_task_assignments_task_user UNIQUE (task_id, user_id)
);

CREATE UNIQUE INDEX uq_task_primary_assignee
  ON task_assignments (task_id)
  WHERE is_primary = TRUE;

CREATE INDEX idx_task_assignments_user_id ON task_assignments (user_id, task_id);

-- Immutable audit trail for task status changes
CREATE TABLE task_history (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  task_id     UUID NOT NULL REFERENCES tasks(id) ON DELETE RESTRICT,
  project_id  UUID NOT NULL REFERENCES projects(id) ON DELETE RESTRICT,
  changed_by  UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
  from_status VARCHAR(16),
  to_status   VARCHAR(16) NOT NULL,
  note        TEXT,
  changed_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  CONSTRAINT chk_task_history_to_status
    CHECK (to_status IN ('TODO', 'DOING', 'DONE')),
  CONSTRAINT chk_task_history_from_status
    CHECK (from_status IS NULL OR from_status IN ('TODO', 'DOING', 'DONE'))
);

CREATE INDEX idx_task_history_task_changed ON task_history (task_id, changed_at DESC);
CREATE INDEX idx_task_history_project_changed ON task_history (project_id, changed_at DESC);

# --- !Downs

DROP TABLE IF EXISTS task_history;
DROP TABLE IF EXISTS task_assignments;
DROP TABLE IF EXISTS tasks;
DROP TABLE IF EXISTS project_members;
DROP TABLE IF EXISTS projects;
