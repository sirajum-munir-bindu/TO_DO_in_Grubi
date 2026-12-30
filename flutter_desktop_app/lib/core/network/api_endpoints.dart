class ApiEndpoints {
  // Health & OpenAPI Docs
  static const String healthLive = '/health/live';
  static const String healthReady = '/health/ready';
  static const String openApiYaml = '/api/openapi.yaml';
  static const String swaggerDocs = '/api/docs';

  // Authentication
  static const String login = '/api/auth/login';
  static const String refresh = '/api/auth/refresh';
  static const String logout = '/api/auth/logout';
  static const String me = '/api/auth/me';

  // Users
  static const String users = '/api/users';
  static const String assignableMembers = '/api/users/assignable-members';
  static String userById(String id) => '/api/users/$id';
  static String userRoles(String id) => '/api/users/$id/roles';
  static String userPermanentDelete(String id) => '/api/users/$id/permanent';

  // Roles & Permissions
  static const String roles = '/api/roles';
  static String roleById(String id) => '/api/roles/$id';
  static const String permissions = '/api/permissions';

  // Projects
  static const String projects = '/api/projects';
  static String projectById(String id) => '/api/projects/$id';
  static String projectManager(String id) => '/api/projects/$id/manager';
  static String projectApprove(String id) => '/api/projects/$id/approve';
  static String projectReject(String id) => '/api/projects/$id/reject';
  static String projectMembers(String id) => '/api/projects/$id/members';
  static String projectMember(String projectId, String userId) => '/api/projects/$projectId/members/$userId';
  static String projectProgress(String id) => '/api/projects/$id/progress';
  static String projectMemberStats(String id) => '/api/projects/$id/member-stats';
  static String projectTasks(String id) => '/api/projects/$id/tasks';

  // Tasks
  static String taskById(String id) => '/api/tasks/$id';
  static String taskStatus(String id) => '/api/tasks/$id/status';
  static String taskHistory(String id) => '/api/tasks/$id/history';

  // Dashboards
  static const String dashboardSuperAdmin = '/api/dashboard/super-admin';
  static const String dashboardAdmin = '/api/dashboard/admin';
  static const String dashboardManager = '/api/dashboard/manager';
  static const String dashboardEmployee = '/api/dashboard/employee';

  // System & Audit Logs
  static const String auditLogs = '/api/audit-logs';
  static const String systemSettings = '/api/system/settings';
}
