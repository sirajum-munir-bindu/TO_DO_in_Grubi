-- Seed System Roles, Permissions, Role-Permission Mappings, and Default System Settings

# --- !Ups

INSERT INTO roles (code, name, description, is_system) VALUES
  ('SUPER_ADMIN',     'Super Admin',     'Full unrestricted system access and security administration', TRUE),
  ('ADMIN',           'Admin',           'Manages employees, project managers, and organizational project oversight', TRUE),
  ('PROJECT_MANAGER', 'Project Manager', 'Creates and manages assigned projects, members, and tasks', TRUE),
  ('EMPLOYEE',        'Employee',        'Views assigned projects and manages own tasks on the Kanban board', TRUE)
ON CONFLICT (code) DO NOTHING;

INSERT INTO permissions (code, resource, action, description) VALUES
  ('users:read_all',           'users',       'read_all',       'View user directory'),
  ('users:create_admin',       'users',       'create_admin',   'Create Admin and Super Admin accounts'),
  ('users:create_manager',     'users',       'create_manager', 'Create Project Manager accounts'),
  ('users:create_employee',    'users',       'create_employee','Create Employee accounts'),
  ('users:update',             'users',       'update',         'Update user profiles and status'),
  ('users:deactivate',         'users',       'deactivate',     'Deactivate user accounts'),
  ('roles:read',               'roles',       'read',           'View roles and permissions'),
  ('roles:manage',             'roles',       'manage',         'Create and modify roles and permission assignments'),
  ('system:settings',          'system',      'settings',       'Manage system-wide settings'),
  ('audit:read',               'audit',       'read',           'View system audit logs'),
  ('projects:read_all',        'projects',    'read_all',       'View all organizational projects'),
  ('projects:read_assigned',   'projects',    'read_assigned',  'View assigned or managed projects'),
  ('projects:create',          'projects',    'create',         'Create new projects'),
  ('projects:update',          'projects',    'update',         'Update project details'),
  ('projects:assign_manager',  'projects',    'assign_manager', 'Assign or reassign a project manager'),
  ('projects:manage_members',  'projects',    'manage_members', 'Add or remove employees from a project'),
  ('tasks:read',               'tasks',       'read',           'View tasks in accessible projects'),
  ('tasks:create',             'tasks',       'create',         'Create tasks in managed projects'),
  ('tasks:update',             'tasks',       'update',         'Update task details and assignees'),
  ('tasks:update_status',      'tasks',       'update_status',  'Transition task status on the Kanban board'),
  ('dashboard:super_admin',    'dashboard',   'super_admin',    'Access Super Admin dashboard'),
  ('dashboard:admin',          'dashboard',   'admin',          'Access Admin dashboard'),
  ('dashboard:manager',        'dashboard',   'manager',        'Access Project Manager dashboard'),
  ('dashboard:employee',       'dashboard',   'employee',       'Access Employee dashboard')
ON CONFLICT (code) DO NOTHING;

-- SUPER_ADMIN receives all permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.code = 'SUPER_ADMIN'
ON CONFLICT DO NOTHING;

-- ADMIN permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
  'users:read_all',
  'users:create_manager',
  'users:create_employee',
  'users:update',
  'users:deactivate',
  'roles:read',
  'projects:read_all',
  'projects:read_assigned',
  'projects:create',
  'projects:update',
  'projects:assign_manager',
  'projects:manage_members',
  'tasks:read',
  'dashboard:admin'
)
WHERE r.code = 'ADMIN'
ON CONFLICT DO NOTHING;

-- PROJECT_MANAGER permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
  'projects:read_assigned',
  'projects:create',
  'projects:update',
  'projects:manage_members',
  'tasks:read',
  'tasks:create',
  'tasks:update',
  'tasks:update_status',
  'dashboard:manager'
)
WHERE r.code = 'PROJECT_MANAGER'
ON CONFLICT DO NOTHING;

-- EMPLOYEE permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
  'projects:read_assigned',
  'tasks:read',
  'tasks:update_status',
  'dashboard:employee'
)
WHERE r.code = 'EMPLOYEE'
ON CONFLICT DO NOTHING;

-- Default system settings
INSERT INTO system_settings (setting_key, setting_value, description) VALUES
  ('org.name',                  'Acme Engineering Corp', 'Organization display name'),
  ('security.session_ttl_min',  '15',                    'Default access token lifetime in minutes'),
  ('security.refresh_ttl_days', '7',                     'Default refresh token lifetime in days'),
  ('security.min_password_len', '10',                    'Minimum password length policy'),
  ('kanban.max_doing_per_proj', '1',                     'Maximum simultaneous DOING tasks per project (enforced by DB constraint)')
ON CONFLICT (setting_key) DO NOTHING;

# --- !Downs

DELETE FROM system_settings WHERE setting_key IN (
  'org.name', 'security.session_ttl_min', 'security.refresh_ttl_days',
  'security.min_password_len', 'kanban.max_doing_per_proj'
);
DELETE FROM role_permissions;
DELETE FROM permissions;
DELETE FROM roles WHERE is_system = TRUE;
