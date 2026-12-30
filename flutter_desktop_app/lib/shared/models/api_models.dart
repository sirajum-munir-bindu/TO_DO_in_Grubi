class PaginationMeta {
  final int page;
  final int pageSize;
  final int total;
  final int totalPages;

  const PaginationMeta({
    required this.page,
    required this.pageSize,
    required this.total,
    required this.totalPages,
  });

  factory PaginationMeta.fromJson(Map<String, dynamic> json) => PaginationMeta(
        page: (json['page'] as num?)?.toInt() ?? 1,
        pageSize: (json['pageSize'] as num?)?.toInt() ?? 20,
        total: (json['total'] as num?)?.toInt() ?? 0,
        totalPages: (json['totalPages'] as num?)?.toInt() ?? 1,
      );
}

class PagedResponse<T> {
  final List<T> data;
  final PaginationMeta meta;

  const PagedResponse({required this.data, required this.meta});
}

class UserDto {
  final String id;
  final String email;
  final String fullName;
  final bool isActive;
  final List<String> roles;
  final List<String> permissions;
  final String? lastLoginAt;
  final String createdAt;
  final String updatedAt;

  const UserDto({
    required this.id,
    required this.email,
    required this.fullName,
    required this.isActive,
    required this.roles,
    required this.permissions,
    this.lastLoginAt,
    required this.createdAt,
    required this.updatedAt,
  });

  bool get isSuperAdmin => roles.contains('SUPER_ADMIN');
  bool get isAdmin => roles.contains('ADMIN');
  bool get isProjectManager => roles.contains('PROJECT_MANAGER');
  bool get isEmployee => roles.contains('EMPLOYEE');

  bool hasRole(String role) => isSuperAdmin || roles.contains(role);
  bool hasExactRole(String role) => roles.contains(role);
  bool hasPermission(String code) => isSuperAdmin || permissions.contains(code);

  String get defaultDashboardRoute {
    if (isSuperAdmin) return '/dashboard/super-admin';
    if (isAdmin) return '/dashboard/admin';
    if (isProjectManager) return '/dashboard/manager';
    return '/dashboard/employee';
  }

  factory UserDto.fromJson(Map<String, dynamic> json) => UserDto(
        id: json['id']?.toString() ?? '',
        email: json['email']?.toString() ?? '',
        fullName: json['fullName']?.toString() ?? '',
        isActive: json['isActive'] as bool? ?? true,
        roles: (json['roles'] as List<dynamic>? ?? const []).map((e) => e.toString()).toList(),
        permissions: (json['permissions'] as List<dynamic>? ?? const []).map((e) => e.toString()).toList(),
        lastLoginAt: json['lastLoginAt']?.toString(),
        createdAt: json['createdAt']?.toString() ?? '',
        updatedAt: json['updatedAt']?.toString() ?? '',
      );
}

class AuthTokenResponse {
  final String accessToken;
  final String tokenType;
  final int expiresInSeconds;
  final UserDto user;

  const AuthTokenResponse({
    required this.accessToken,
    required this.tokenType,
    required this.expiresInSeconds,
    required this.user,
  });

  factory AuthTokenResponse.fromJson(Map<String, dynamic> json) => AuthTokenResponse(
        accessToken: json['accessToken']?.toString() ?? '',
        tokenType: json['tokenType']?.toString() ?? 'Bearer',
        expiresInSeconds: (json['expiresInSeconds'] as num?)?.toInt() ?? 900,
        user: UserDto.fromJson(Map<String, dynamic>.from(json['user'] as Map)),
      );
}

class RoleDto {
  final String id;
  final String code;
  final String name;
  final String? description;
  final bool isSystem;
  final List<String> permissions;
  final String createdAt;
  final String updatedAt;

  const RoleDto({
    required this.id,
    required this.code,
    required this.name,
    this.description,
    required this.isSystem,
    required this.permissions,
    required this.createdAt,
    required this.updatedAt,
  });

  factory RoleDto.fromJson(Map<String, dynamic> json) => RoleDto(
        id: json['id']?.toString() ?? '',
        code: json['code']?.toString() ?? '',
        name: json['name']?.toString() ?? '',
        description: json['description']?.toString(),
        isSystem: json['isSystem'] as bool? ?? false,
        permissions: (json['permissions'] as List<dynamic>? ?? const []).map((e) => e.toString()).toList(),
        createdAt: json['createdAt']?.toString() ?? '',
        updatedAt: json['updatedAt']?.toString() ?? '',
      );
}

class PermissionDto {
  final String id;
  final String code;
  final String resource;
  final String action;
  final String? description;

  const PermissionDto({
    required this.id,
    required this.code,
    required this.resource,
    required this.action,
    this.description,
  });

  factory PermissionDto.fromJson(Map<String, dynamic> json) => PermissionDto(
        id: json['id']?.toString() ?? '',
        code: json['code']?.toString() ?? '',
        resource: json['resource']?.toString() ?? '',
        action: json['action']?.toString() ?? '',
        description: json['description']?.toString(),
      );
}

class TaskCounts {
  final int todo;
  final int doing;
  final int done;
  final int total;

  const TaskCounts({
    required this.todo,
    required this.doing,
    required this.done,
    required this.total,
  });

  factory TaskCounts.fromJson(Map<String, dynamic>? json) {
    final todo = (json?['todo'] as num?)?.toInt() ?? 0;
    final doing = (json?['doing'] as num?)?.toInt() ?? 0;
    final done = (json?['done'] as num?)?.toInt() ?? 0;
    final total = (json?['total'] as num?)?.toInt() ?? (todo + doing + done);
    return TaskCounts(todo: todo, doing: doing, done: done, total: total);
  }
}

class ProjectDto {
  final String id;
  final String name;
  final String description;
  final String? startDate;
  final String? endDate;
  final String? managerId;
  final String? managerName;
  final String status;
  final String approvalStatus;
  final String? approvedBy;
  final String? approvedByName;
  final String? approvedAt;
  final String? rejectionReason;
  final String createdBy;
  final int memberCount;
  final TaskCounts taskCounts;
  final int progressPercent;
  final String createdAt;
  final String updatedAt;
  final String? archivedAt;

  const ProjectDto({
    required this.id,
    required this.name,
    required this.description,
    this.startDate,
    this.endDate,
    this.managerId,
    this.managerName,
    required this.status,
    required this.approvalStatus,
    this.approvedBy,
    this.approvedByName,
    this.approvedAt,
    this.rejectionReason,
    required this.createdBy,
    required this.memberCount,
    required this.taskCounts,
    required this.progressPercent,
    required this.createdAt,
    required this.updatedAt,
    this.archivedAt,
  });

  factory ProjectDto.fromJson(Map<String, dynamic> json) => ProjectDto(
        id: json['id']?.toString() ?? '',
        name: json['name']?.toString() ?? '',
        description: json['description']?.toString() ?? '',
        startDate: json['startDate']?.toString(),
        endDate: json['endDate']?.toString(),
        managerId: json['managerId']?.toString(),
        managerName: json['managerName']?.toString(),
        status: json['status']?.toString() ?? 'PLANNING',
        approvalStatus: json['approvalStatus']?.toString() ?? 'PENDING_APPROVAL',
        approvedBy: json['approvedBy']?.toString(),
        approvedByName: json['approvedByName']?.toString(),
        approvedAt: json['approvedAt']?.toString(),
        rejectionReason: json['rejectionReason']?.toString(),
        createdBy: json['createdBy']?.toString() ?? '',
        memberCount: (json['memberCount'] as num?)?.toInt() ?? 0,
        taskCounts: TaskCounts.fromJson(
          json['taskCounts'] is Map ? Map<String, dynamic>.from(json['taskCounts'] as Map) : null,
        ),
        progressPercent: (json['progressPercent'] as num?)?.toInt() ?? 0,
        createdAt: json['createdAt']?.toString() ?? '',
        updatedAt: json['updatedAt']?.toString() ?? '',
        archivedAt: json['archivedAt']?.toString(),
      );
}

class AssignableMemberDto {
  final String id;
  final String fullName;
  final String email;
  final List<String> roles;

  const AssignableMemberDto({
    required this.id,
    required this.fullName,
    required this.email,
    required this.roles,
  });

  factory AssignableMemberDto.fromJson(Map<String, dynamic> json) => AssignableMemberDto(
        id: json['id']?.toString() ?? '',
        fullName: json['fullName']?.toString() ?? '',
        email: json['email']?.toString() ?? '',
        roles: (json['roles'] as List<dynamic>? ?? const []).map((e) => e.toString()).toList(),
      );
}

class ProjectMemberDto {
  final String projectId;
  final String userId;
  final String email;
  final String fullName;
  final List<String> roles;
  final bool isActive;
  final String addedBy;
  final String joinedAt;

  const ProjectMemberDto({
    required this.projectId,
    required this.userId,
    required this.email,
    required this.fullName,
    required this.roles,
    required this.isActive,
    required this.addedBy,
    required this.joinedAt,
  });

  factory ProjectMemberDto.fromJson(Map<String, dynamic> json) => ProjectMemberDto(
        projectId: json['projectId']?.toString() ?? '',
        userId: json['userId']?.toString() ?? '',
        email: json['email']?.toString() ?? '',
        fullName: json['fullName']?.toString() ?? '',
        roles: (json['roles'] as List<dynamic>? ?? const []).map((e) => e.toString()).toList(),
        isActive: json['isActive'] as bool? ?? true,
        addedBy: json['addedBy']?.toString() ?? '',
        joinedAt: json['joinedAt']?.toString() ?? '',
      );
}

class ProjectMemberStatDto {
  final String userId;
  final String fullName;
  final String email;
  final List<String> roles;
  final bool isActive;
  final int todoCount;
  final int doingCount;
  final int doneCount;
  final int pendingCount;
  final int overdueCount;
  final int totalTasks;
  final int completionPercent;

  const ProjectMemberStatDto({
    required this.userId,
    required this.fullName,
    required this.email,
    required this.roles,
    required this.isActive,
    required this.todoCount,
    required this.doingCount,
    required this.doneCount,
    required this.pendingCount,
    required this.overdueCount,
    required this.totalTasks,
    required this.completionPercent,
  });

  factory ProjectMemberStatDto.fromJson(Map<String, dynamic> json) => ProjectMemberStatDto(
        userId: json['userId']?.toString() ?? '',
        fullName: json['fullName']?.toString() ?? '',
        email: json['email']?.toString() ?? '',
        roles: (json['roles'] as List<dynamic>? ?? const []).map((e) => e.toString()).toList(),
        isActive: json['isActive'] as bool? ?? true,
        todoCount: (json['todoCount'] as num?)?.toInt() ?? 0,
        doingCount: (json['doingCount'] as num?)?.toInt() ?? 0,
        doneCount: (json['doneCount'] as num?)?.toInt() ?? 0,
        pendingCount: (json['pendingCount'] as num?)?.toInt() ?? 0,
        overdueCount: (json['overdueCount'] as num?)?.toInt() ?? 0,
        totalTasks: (json['totalTasks'] as num?)?.toInt() ?? 0,
        completionPercent: (json['completionPercent'] as num?)?.toInt() ?? 0,
      );
}

class ProjectMemberStatsResponse {
  final String projectId;
  final String projectName;
  final int unassignedTasks;
  final List<ProjectMemberStatDto> members;

  const ProjectMemberStatsResponse({
    required this.projectId,
    required this.projectName,
    required this.unassignedTasks,
    required this.members,
  });

  factory ProjectMemberStatsResponse.fromJson(Map<String, dynamic> json) => ProjectMemberStatsResponse(
        projectId: json['projectId']?.toString() ?? '',
        projectName: json['projectName']?.toString() ?? '',
        unassignedTasks: (json['unassignedTasks'] as num?)?.toInt() ?? 0,
        members: (json['members'] as List<dynamic>? ?? const [])
            .map((e) => ProjectMemberStatDto.fromJson(Map<String, dynamic>.from(e as Map)))
            .toList(),
      );
}

class TaskDto {
  final String id;
  final String projectId;
  final String projectName;
  final String title;
  final String description;
  final String? assigneeId;
  final String? assigneeName;
  final String? assigneeEmail;
  final String createdBy;
  final String? createdByName;
  final String priority;
  final String status;
  final String? startDate;
  final String? dueDate;
  final String? completedAt;
  final int version;
  final String createdAt;
  final String updatedAt;

  const TaskDto({
    required this.id,
    required this.projectId,
    required this.projectName,
    required this.title,
    required this.description,
    this.assigneeId,
    this.assigneeName,
    this.assigneeEmail,
    required this.createdBy,
    this.createdByName,
    required this.priority,
    required this.status,
    this.startDate,
    this.dueDate,
    this.completedAt,
    required this.version,
    required this.createdAt,
    required this.updatedAt,
  });

  factory TaskDto.fromJson(Map<String, dynamic> json) => TaskDto(
        id: json['id']?.toString() ?? '',
        projectId: json['projectId']?.toString() ?? '',
        projectName: json['projectName']?.toString() ?? '',
        title: json['title']?.toString() ?? '',
        description: json['description']?.toString() ?? '',
        assigneeId: json['assigneeId']?.toString(),
        assigneeName: json['assigneeName']?.toString(),
        assigneeEmail: json['assigneeEmail']?.toString(),
        createdBy: json['createdBy']?.toString() ?? '',
        createdByName: json['createdByName']?.toString(),
        priority: json['priority']?.toString() ?? 'MEDIUM',
        status: json['status']?.toString() ?? 'TODO',
        startDate: json['startDate']?.toString(),
        dueDate: json['dueDate']?.toString(),
        completedAt: json['completedAt']?.toString(),
        version: (json['version'] as num?)?.toInt() ?? 1,
        createdAt: json['createdAt']?.toString() ?? '',
        updatedAt: json['updatedAt']?.toString() ?? '',
      );
}

class TaskHistoryDto {
  final String id;
  final String taskId;
  final String projectId;
  final String changedBy;
  final String? changedByName;
  final String? fromStatus;
  final String toStatus;
  final String? note;
  final String changedAt;

  const TaskHistoryDto({
    required this.id,
    required this.taskId,
    required this.projectId,
    required this.changedBy,
    this.changedByName,
    this.fromStatus,
    required this.toStatus,
    this.note,
    required this.changedAt,
  });

  factory TaskHistoryDto.fromJson(Map<String, dynamic> json) => TaskHistoryDto(
        id: json['id']?.toString() ?? '',
        taskId: json['taskId']?.toString() ?? '',
        projectId: json['projectId']?.toString() ?? '',
        changedBy: json['changedBy']?.toString() ?? '',
        changedByName: json['changedByName']?.toString(),
        fromStatus: json['fromStatus']?.toString(),
        toStatus: json['toStatus']?.toString() ?? '',
        note: json['note']?.toString(),
        changedAt: json['changedAt']?.toString() ?? '',
      );
}

class AuditLogDto {
  final String id;
  final String? actorId;
  final String? actorEmail;
  final String action;
  final String entityType;
  final String? entityId;
  final Map<String, dynamic> metadata;
  final String? ipAddress;
  final String? userAgent;
  final String createdAt;

  const AuditLogDto({
    required this.id,
    this.actorId,
    this.actorEmail,
    required this.action,
    required this.entityType,
    this.entityId,
    required this.metadata,
    this.ipAddress,
    this.userAgent,
    required this.createdAt,
  });

  factory AuditLogDto.fromJson(Map<String, dynamic> json) => AuditLogDto(
        id: json['id']?.toString() ?? '',
        actorId: json['actorId']?.toString(),
        actorEmail: json['actorEmail']?.toString(),
        action: json['action']?.toString() ?? '',
        entityType: json['entityType']?.toString() ?? '',
        entityId: json['entityId']?.toString(),
        metadata: json['metadata'] is Map
            ? Map<String, dynamic>.from(json['metadata'] as Map)
            : const {},
        ipAddress: json['ipAddress']?.toString(),
        userAgent: json['userAgent']?.toString(),
        createdAt: json['createdAt']?.toString() ?? '',
      );
}

class SystemSettingDto {
  final String key;
  final String value;
  final String? description;
  final String? updatedBy;
  final String updatedAt;

  const SystemSettingDto({
    required this.key,
    required this.value,
    this.description,
    this.updatedBy,
    required this.updatedAt,
  });

  factory SystemSettingDto.fromJson(Map<String, dynamic> json) => SystemSettingDto(
        key: json['key']?.toString() ?? '',
        value: json['value']?.toString() ?? '',
        description: json['description']?.toString(),
        updatedBy: json['updatedBy']?.toString(),
        updatedAt: json['updatedAt']?.toString() ?? '',
      );
}

class HealthStatusDto {
  final String status;
  final String postgresql;
  final String valkey;

  const HealthStatusDto({
    required this.status,
    required this.postgresql,
    required this.valkey,
  });

  bool get isUp => status == 'UP';

  factory HealthStatusDto.fromJson(Map<String, dynamic> json) {
    final checks = json['checks'] is Map ? Map<String, dynamic>.from(json['checks'] as Map) : const <String, dynamic>{};
    return HealthStatusDto(
      status: json['status']?.toString() ?? 'DOWN',
      postgresql: checks['postgresql']?.toString() ?? 'UNKNOWN',
      valkey: checks['valkey']?.toString() ?? 'UNKNOWN',
    );
  }
}

class SuperAdminDashboardDto {
  final int totalUsers;
  final int totalAdmins;
  final int totalProjectManagers;
  final int totalEmployees;
  final int totalProjects;
  final int pendingApprovalsCount;
  final int activeProjects;
  final int planningProjects;
  final int completedProjects;
  final TaskCounts taskCounts;
  final List<AuditLogDto> recentActivity;

  const SuperAdminDashboardDto({
    required this.totalUsers,
    required this.totalAdmins,
    required this.totalProjectManagers,
    required this.totalEmployees,
    required this.totalProjects,
    required this.pendingApprovalsCount,
    required this.activeProjects,
    required this.planningProjects,
    required this.completedProjects,
    required this.taskCounts,
    required this.recentActivity,
  });

  factory SuperAdminDashboardDto.fromJson(Map<String, dynamic> json) => SuperAdminDashboardDto(
        totalUsers: (json['totalUsers'] as num?)?.toInt() ?? 0,
        totalAdmins: (json['totalAdmins'] as num?)?.toInt() ?? 0,
        totalProjectManagers: (json['totalProjectManagers'] as num?)?.toInt() ?? 0,
        totalEmployees: (json['totalEmployees'] as num?)?.toInt() ?? 0,
        totalProjects: (json['totalProjects'] as num?)?.toInt() ?? 0,
        pendingApprovalsCount: (json['pendingApprovalsCount'] as num?)?.toInt() ?? 0,
        activeProjects: (json['activeProjects'] as num?)?.toInt() ?? 0,
        planningProjects: (json['planningProjects'] as num?)?.toInt() ?? 0,
        completedProjects: (json['completedProjects'] as num?)?.toInt() ?? 0,
        taskCounts: TaskCounts.fromJson(
          json['taskCounts'] is Map ? Map<String, dynamic>.from(json['taskCounts'] as Map) : null,
        ),
        recentActivity: (json['recentActivity'] as List<dynamic>? ?? const [])
            .map((e) => AuditLogDto.fromJson(Map<String, dynamic>.from(e as Map)))
            .toList(),
      );
}

class AdminDashboardDto {
  final int totalEmployees;
  final int totalProjectManagers;
  final int totalProjects;
  final int pendingApprovalsCount;
  final int activeProjects;
  final int completedProjects;
  final List<ProjectDto> pendingApprovals;
  final List<ProjectDto> projects;

  const AdminDashboardDto({
    required this.totalEmployees,
    required this.totalProjectManagers,
    required this.totalProjects,
    required this.pendingApprovalsCount,
    required this.activeProjects,
    required this.completedProjects,
    required this.pendingApprovals,
    required this.projects,
  });

  factory AdminDashboardDto.fromJson(Map<String, dynamic> json) => AdminDashboardDto(
        totalEmployees: (json['totalEmployees'] as num?)?.toInt() ?? 0,
        totalProjectManagers: (json['totalProjectManagers'] as num?)?.toInt() ?? 0,
        totalProjects: (json['totalProjects'] as num?)?.toInt() ?? 0,
        pendingApprovalsCount: (json['pendingApprovalsCount'] as num?)?.toInt() ?? 0,
        activeProjects: (json['activeProjects'] as num?)?.toInt() ?? 0,
        completedProjects: (json['completedProjects'] as num?)?.toInt() ?? 0,
        pendingApprovals: (json['pendingApprovals'] as List<dynamic>? ?? const [])
            .map((e) => ProjectDto.fromJson(Map<String, dynamic>.from(e as Map)))
            .toList(),
        projects: (json['projects'] as List<dynamic>? ?? const [])
            .map((e) => ProjectDto.fromJson(Map<String, dynamic>.from(e as Map)))
            .toList(),
      );
}

class ManagerDashboardDto {
  final int myProjectsCount;
  final int totalMembers;
  final int totalTasks;
  final int todoTasks;
  final int doingTasks;
  final int doneTasks;
  final List<ProjectDto> projects;

  const ManagerDashboardDto({
    required this.myProjectsCount,
    required this.totalMembers,
    required this.totalTasks,
    required this.todoTasks,
    required this.doingTasks,
    required this.doneTasks,
    required this.projects,
  });

  factory ManagerDashboardDto.fromJson(Map<String, dynamic> json) => ManagerDashboardDto(
        myProjectsCount: (json['myProjectsCount'] as num?)?.toInt() ?? 0,
        totalMembers: (json['totalMembers'] as num?)?.toInt() ?? 0,
        totalTasks: (json['totalTasks'] as num?)?.toInt() ?? 0,
        todoTasks: (json['todoTasks'] as num?)?.toInt() ?? 0,
        doingTasks: (json['doingTasks'] as num?)?.toInt() ?? 0,
        doneTasks: (json['doneTasks'] as num?)?.toInt() ?? 0,
        projects: (json['projects'] as List<dynamic>? ?? const [])
            .map((e) => ProjectDto.fromJson(Map<String, dynamic>.from(e as Map)))
            .toList(),
      );
}

class EmployeeDashboardDto {
  final int myProjectsCount;
  final int assignedTasksCount;
  final int pendingCount;
  final int todoCount;
  final int doingCount;
  final int doneCount;
  final List<ProjectDto> projects;
  final List<TaskDto> upcomingDeadlines;
  final List<TaskDto> recentlyUpdated;

  const EmployeeDashboardDto({
    required this.myProjectsCount,
    required this.assignedTasksCount,
    required this.pendingCount,
    required this.todoCount,
    required this.doingCount,
    required this.doneCount,
    required this.projects,
    required this.upcomingDeadlines,
    required this.recentlyUpdated,
  });

  factory EmployeeDashboardDto.fromJson(Map<String, dynamic> json) {
    final todo = (json['todoCount'] as num?)?.toInt() ?? 0;
    final doing = (json['doingCount'] as num?)?.toInt() ?? 0;
    return EmployeeDashboardDto(
      myProjectsCount: (json['myProjectsCount'] as num?)?.toInt() ?? 0,
      assignedTasksCount: (json['assignedTasksCount'] as num?)?.toInt() ?? 0,
      pendingCount: (json['pendingCount'] as num?)?.toInt() ?? (todo + doing),
      todoCount: todo,
      doingCount: doing,
      doneCount: (json['doneCount'] as num?)?.toInt() ?? 0,
      projects: (json['projects'] as List<dynamic>? ?? const [])
          .map((e) => ProjectDto.fromJson(Map<String, dynamic>.from(e as Map)))
          .toList(),
      upcomingDeadlines: (json['upcomingDeadlines'] as List<dynamic>? ?? const [])
          .map((e) => TaskDto.fromJson(Map<String, dynamic>.from(e as Map)))
          .toList(),
      recentlyUpdated: (json['recentlyUpdated'] as List<dynamic>? ?? const [])
          .map((e) => TaskDto.fromJson(Map<String, dynamic>.from(e as Map)))
          .toList(),
    );
  }
}
