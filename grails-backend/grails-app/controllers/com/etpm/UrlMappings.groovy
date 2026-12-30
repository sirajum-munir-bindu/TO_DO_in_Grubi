package com.etpm

class UrlMappings {
    static mappings = {
        // Health & OpenAPI Docs
        '/health/live'(controller: 'health', action: [GET: 'live'])
        '/health/ready'(controller: 'health', action: [GET: 'ready'])
        '/api/openapi.yaml'(controller: 'docs', action: [GET: 'openApiSpec'])
        '/api/docs'(controller: 'docs', action: [GET: 'swaggerUi'])

        // Authentication
        '/api/auth/login'(controller: 'auth', action: [POST: 'login'])
        '/api/auth/refresh'(controller: 'auth', action: [POST: 'refresh'])
        '/api/auth/logout'(controller: 'auth', action: [POST: 'logout'])
        '/api/auth/me'(controller: 'auth', action: [GET: 'me'])

        // Users (note static route before parameterized route)
        '/api/users/assignable-members'(controller: 'user', action: [GET: 'assignableMembers'])
        '/api/users'(controller: 'user', action: [GET: 'list', POST: 'create'])
        "/api/users/$id/roles"(controller: 'user', action: [PATCH: 'updateRoles'])
        "/api/users/$id/permanent"(controller: 'user', action: [DELETE: 'deletePermanent'])
        "/api/users/$id"(controller: 'user', action: [GET: 'getById', PUT: 'update', DELETE: 'deactivate'])

        // Roles & Permissions
        '/api/roles'(controller: 'role', action: [GET: 'list', POST: 'create'])
        "/api/roles/$id"(controller: 'role', action: [PUT: 'update'])
        '/api/permissions'(controller: 'role', action: [GET: 'listPermissions'])

        // Projects
        '/api/projects'(controller: 'project', action: [GET: 'list', POST: 'create'])
        "/api/projects/$id/manager"(controller: 'project', action: [PATCH: 'assignManager'])
        "/api/projects/$id/approve"(controller: 'project', action: [PATCH: 'approve'])
        "/api/projects/$id/reject"(controller: 'project', action: [PATCH: 'reject'])
        "/api/projects/$id/members/$userId"(controller: 'project', action: [DELETE: 'removeMember'])
        "/api/projects/$id/members"(controller: 'project', action: [GET: 'listMembers', POST: 'addMember'])
        "/api/projects/$id/progress"(controller: 'project', action: [GET: 'progress'])
        "/api/projects/$id/member-stats"(controller: 'project', action: [GET: 'memberStats'])
        "/api/projects/$id/tasks"(controller: 'task', action: [GET: 'listByProject', POST: 'create'])
        "/api/projects/$id"(controller: 'project', action: [GET: 'getById', PUT: 'update', DELETE: 'delete'])

        // Tasks
        "/api/tasks/$id/status"(controller: 'task', action: [PATCH: 'updateStatus'])
        "/api/tasks/$id/history"(controller: 'task', action: [GET: 'history'])
        "/api/tasks/$id"(controller: 'task', action: [GET: 'getById', PUT: 'update'])

        // Dashboards
        '/api/dashboard/super-admin'(controller: 'dashboard', action: [GET: 'superAdmin'])
        '/api/dashboard/admin'(controller: 'dashboard', action: [GET: 'admin'])
        '/api/dashboard/manager'(controller: 'dashboard', action: [GET: 'manager'])
        '/api/dashboard/employee'(controller: 'dashboard', action: [GET: 'employee'])

        // System Settings & Audit Logs
        '/api/audit-logs'(controller: 'system', action: [GET: 'auditLogs'])
        '/api/system/settings'(controller: 'system', action: [GET: 'listSettings', PUT: 'updateSetting'])

        // Error handling
        '404'(controller: 'error', action: 'notFound')
        '405'(controller: 'error', action: 'methodNotAllowed')
        '500'(controller: 'error', action: 'internalError')
    }
}
