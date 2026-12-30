-- Add Project Approval Workflow (Manager submits with members & tasks; Admin approves before members see it)

# --- !Ups

-- Default to 'APPROVED' during ALTER so pre-existing live projects remain visible to assigned members
ALTER TABLE projects
  ADD COLUMN IF NOT EXISTS approval_status VARCHAR(24) NOT NULL DEFAULT 'APPROVED',
  ADD COLUMN IF NOT EXISTS approved_by UUID REFERENCES users(id) ON DELETE RESTRICT,
  ADD COLUMN IF NOT EXISTS approved_at TIMESTAMPTZ,
  ADD COLUMN IF NOT EXISTS rejection_reason TEXT;

-- All newly created projects default to PENDING_APPROVAL unless explicitly approved on creation by Admin/Super Admin
ALTER TABLE projects
  ALTER COLUMN approval_status SET DEFAULT 'PENDING_APPROVAL';

ALTER TABLE projects
  DROP CONSTRAINT IF EXISTS chk_projects_approval_status;

ALTER TABLE projects
  ADD CONSTRAINT chk_projects_approval_status
    CHECK (approval_status IN ('PENDING_APPROVAL', 'APPROVED', 'REJECTED'));

CREATE INDEX IF NOT EXISTS idx_projects_approval_status ON projects (approval_status);

INSERT INTO permissions (code, resource, action, description) VALUES
  ('projects:approve', 'projects', 'approve', 'Approve or reject projects submitted by Project Managers')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'projects:approve'
WHERE r.code IN ('SUPER_ADMIN', 'ADMIN')
ON CONFLICT DO NOTHING;

# --- !Downs

DELETE FROM role_permissions WHERE permission_id IN (SELECT id FROM permissions WHERE code = 'projects:approve');
DELETE FROM permissions WHERE code = 'projects:approve';
DROP INDEX IF EXISTS idx_projects_approval_status;
ALTER TABLE projects
  DROP CONSTRAINT IF EXISTS chk_projects_approval_status,
  DROP COLUMN IF EXISTS rejection_reason,
  DROP COLUMN IF EXISTS approved_at,
  DROP COLUMN IF EXISTS approved_by,
  DROP COLUMN IF EXISTS approval_status;
