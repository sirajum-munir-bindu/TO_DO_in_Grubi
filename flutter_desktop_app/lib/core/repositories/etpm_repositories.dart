import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../network/api_client.dart';
import '../network/api_endpoints.dart';
import '../providers.dart';
import '../../shared/models/api_models.dart';

class DashboardRepository {
  final ApiClient _client;
  DashboardRepository(this._client);

  Future<HealthStatusDto> healthReady() async {
    final res = await _client.get(ApiEndpoints.healthReady) as Map<String, dynamic>;
    return HealthStatusDto.fromJson(res);
  }

  Future<SuperAdminDashboardDto> superAdmin() async {
    final res = await _client.get(ApiEndpoints.dashboardSuperAdmin) as Map<String, dynamic>;
    return SuperAdminDashboardDto.fromJson(Map<String, dynamic>.from(res['data'] as Map));
  }

  Future<AdminDashboardDto> admin() async {
    final res = await _client.get(ApiEndpoints.dashboardAdmin) as Map<String, dynamic>;
    return AdminDashboardDto.fromJson(Map<String, dynamic>.from(res['data'] as Map));
  }

  Future<ManagerDashboardDto> manager() async {
    final res = await _client.get(ApiEndpoints.dashboardManager) as Map<String, dynamic>;
    return ManagerDashboardDto.fromJson(Map<String, dynamic>.from(res['data'] as Map));
  }

  Future<EmployeeDashboardDto> employee() async {
    final res = await _client.get(ApiEndpoints.dashboardEmployee) as Map<String, dynamic>;
    return EmployeeDashboardDto.fromJson(Map<String, dynamic>.from(res['data'] as Map));
  }
}

class UserRepository {
  final ApiClient _client;
  UserRepository(this._client);

  Future<PagedResponse<UserDto>> list({
    int page = 1,
    int pageSize = 20,
    String? search,
    String? role,
    String? isActive,
  }) async {
    final res = await _client.get(
      ApiEndpoints.users,
      queryParameters: {
        'page': page,
        'pageSize': pageSize,
        'search': search,
        'role': role,
        'isActive': (isActive == 'true' || isActive == 'false') ? isActive : null,
      },
    ) as Map<String, dynamic>;
    final list = (res['data'] as List<dynamic>? ?? const [])
        .map((e) => UserDto.fromJson(Map<String, dynamic>.from(e as Map)))
        .toList();
    final meta = PaginationMeta.fromJson(Map<String, dynamic>.from(res['meta'] as Map? ?? const {}));
    return PagedResponse(data: list, meta: meta);
  }

  Future<UserDto> create({
    required String email,
    required String fullName,
    required String password,
    required List<String> roles,
  }) async {
    final res = await _client.post(
      ApiEndpoints.users,
      data: {'email': email, 'fullName': fullName, 'password': password, 'roles': roles},
    ) as Map<String, dynamic>;
    return UserDto.fromJson(Map<String, dynamic>.from(res['data'] as Map));
  }

  Future<UserDto> update(String id, {required String fullName, bool? isActive}) async {
    final res = await _client.put(
      ApiEndpoints.userById(id),
      data: {'fullName': fullName, if (isActive != null) 'isActive': isActive},
    ) as Map<String, dynamic>;
    return UserDto.fromJson(Map<String, dynamic>.from(res['data'] as Map));
  }

  Future<UserDto> updateRoles(String id, List<String> roles) async {
    final res = await _client.patch(
      ApiEndpoints.userRoles(id),
      data: {'roles': roles},
    ) as Map<String, dynamic>;
    return UserDto.fromJson(Map<String, dynamic>.from(res['data'] as Map));
  }

  Future<void> deactivate(String id) async {
    await _client.delete(ApiEndpoints.userById(id));
  }

  Future<void> deletePermanent(String id) async {
    await _client.delete(ApiEndpoints.userPermanentDelete(id));
  }

  Future<List<AssignableMemberDto>> listAssignableMembers() async {
    final res = await _client.get(ApiEndpoints.assignableMembers) as Map<String, dynamic>;
    return (res['data'] as List<dynamic>? ?? const [])
        .map((e) => AssignableMemberDto.fromJson(Map<String, dynamic>.from(e as Map)))
        .toList();
  }
}

class RoleRepository {
  final ApiClient _client;
  RoleRepository(this._client);

  Future<List<RoleDto>> list() async {
    final res = await _client.get(ApiEndpoints.roles) as Map<String, dynamic>;
    return (res['data'] as List<dynamic>? ?? const [])
        .map((e) => RoleDto.fromJson(Map<String, dynamic>.from(e as Map)))
        .toList();
  }

  Future<List<PermissionDto>> listPermissions() async {
    final res = await _client.get(ApiEndpoints.permissions) as Map<String, dynamic>;
    return (res['data'] as List<dynamic>? ?? const [])
        .map((e) => PermissionDto.fromJson(Map<String, dynamic>.from(e as Map)))
        .toList();
  }

  Future<RoleDto> create({
    required String code,
    required String name,
    String? description,
    required List<String> permissionCodes,
  }) async {
    final res = await _client.post(
      ApiEndpoints.roles,
      data: {
        'code': code,
        'name': name,
        if (description != null && description.trim().isNotEmpty) 'description': description.trim(),
        'permissionCodes': permissionCodes,
      },
    ) as Map<String, dynamic>;
    return RoleDto.fromJson(Map<String, dynamic>.from(res['data'] as Map));
  }

  Future<RoleDto> update(
    String id, {
    required String name,
    String? description,
    required List<String> permissionCodes,
  }) async {
    final res = await _client.put(
      ApiEndpoints.roleById(id),
      data: {
        'name': name,
        if (description != null && description.trim().isNotEmpty) 'description': description.trim(),
        'permissionCodes': permissionCodes,
      },
    ) as Map<String, dynamic>;
    return RoleDto.fromJson(Map<String, dynamic>.from(res['data'] as Map));
  }
}

class ProjectRepository {
  final ApiClient _client;
  ProjectRepository(this._client);

  Future<PagedResponse<ProjectDto>> list({
    int page = 1,
    int pageSize = 20,
    String? search,
    String? status,
    String? approvalStatus,
  }) async {
    final res = await _client.get(
      ApiEndpoints.projects,
      queryParameters: {
        'page': page,
        'pageSize': pageSize,
        'search': search,
        'status': status,
        'approvalStatus': approvalStatus,
      },
    ) as Map<String, dynamic>;
    final list = (res['data'] as List<dynamic>? ?? const [])
        .map((e) => ProjectDto.fromJson(Map<String, dynamic>.from(e as Map)))
        .toList();
    final meta = PaginationMeta.fromJson(Map<String, dynamic>.from(res['meta'] as Map? ?? const {}));
    return PagedResponse(data: list, meta: meta);
  }

  Future<ProjectDto> getById(String id) async {
    final res = await _client.get(ApiEndpoints.projectById(id)) as Map<String, dynamic>;
    return ProjectDto.fromJson(Map<String, dynamic>.from(res['data'] as Map));
  }

  Future<ProjectDto> create({
    required String name,
    String? description,
    String? startDate,
    String? endDate,
    String? managerId,
    String? status,
    List<String>? memberIds,
  }) async {
    final res = await _client.post(
      ApiEndpoints.projects,
      data: {
        'name': name,
        if (description != null) 'description': description,
        if (startDate != null && startDate.isNotEmpty) 'startDate': startDate,
        if (endDate != null && endDate.isNotEmpty) 'endDate': endDate,
        if (managerId != null && managerId.isNotEmpty) 'managerId': managerId,
        if (status != null && status.isNotEmpty) 'status': status,
        if (memberIds != null && memberIds.isNotEmpty) 'memberIds': memberIds,
      },
    ) as Map<String, dynamic>;
    return ProjectDto.fromJson(Map<String, dynamic>.from(res['data'] as Map));
  }

  Future<ProjectDto> update(
    String id, {
    required String name,
    String? description,
    String? startDate,
    String? endDate,
    String? status,
  }) async {
    final res = await _client.put(
      ApiEndpoints.projectById(id),
      data: {
        'name': name,
        if (description != null) 'description': description,
        if (startDate != null && startDate.isNotEmpty) 'startDate': startDate,
        if (endDate != null && endDate.isNotEmpty) 'endDate': endDate,
        if (status != null && status.isNotEmpty) 'status': status,
      },
    ) as Map<String, dynamic>;
    return ProjectDto.fromJson(Map<String, dynamic>.from(res['data'] as Map));
  }

  Future<ProjectDto> assignManager(String id, String managerId) async {
    final res = await _client.patch(
      ApiEndpoints.projectManager(id),
      data: {'managerId': managerId},
    ) as Map<String, dynamic>;
    return ProjectDto.fromJson(Map<String, dynamic>.from(res['data'] as Map));
  }

  Future<List<ProjectMemberDto>> listMembers(String id) async {
    final res = await _client.get(ApiEndpoints.projectMembers(id)) as Map<String, dynamic>;
    return (res['data'] as List<dynamic>? ?? const [])
        .map((e) => ProjectMemberDto.fromJson(Map<String, dynamic>.from(e as Map)))
        .toList();
  }

  Future<List<ProjectMemberDto>> addMember(String id, String userId) async {
    final res = await _client.post(
      ApiEndpoints.projectMembers(id),
      data: {'userId': userId},
    ) as Map<String, dynamic>;
    return (res['data'] as List<dynamic>? ?? const [])
        .map((e) => ProjectMemberDto.fromJson(Map<String, dynamic>.from(e as Map)))
        .toList();
  }

  Future<void> removeMember(String id, String userId) async {
    await _client.delete(ApiEndpoints.projectMember(id, userId));
  }

  Future<ProjectMemberStatsResponse> getMemberStats(String id) async {
    final res = await _client.get(ApiEndpoints.projectMemberStats(id)) as Map<String, dynamic>;
    return ProjectMemberStatsResponse.fromJson(Map<String, dynamic>.from(res['data'] as Map));
  }

  Future<ProjectDto> approve(String id) async {
    final res = await _client.patch(ApiEndpoints.projectApprove(id)) as Map<String, dynamic>;
    return ProjectDto.fromJson(Map<String, dynamic>.from(res['data'] as Map));
  }

  Future<ProjectDto> reject(String id, String? reason) async {
    final res = await _client.patch(
      ApiEndpoints.projectReject(id),
      data: {'reason': (reason != null && reason.trim().isNotEmpty) ? reason.trim() : null},
    ) as Map<String, dynamic>;
    return ProjectDto.fromJson(Map<String, dynamic>.from(res['data'] as Map));
  }

  Future<void> delete(String id) async {
    await _client.delete(ApiEndpoints.projectById(id));
  }
}

class TaskRepository {
  final ApiClient _client;
  TaskRepository(this._client);

  Future<List<TaskDto>> listByProject(
    String projectId, {
    String? status,
    String? priority,
    String? assigneeId,
    String? search,
  }) async {
    final res = await _client.get(
      ApiEndpoints.projectTasks(projectId),
      queryParameters: {
        'status': status,
        'priority': priority,
        'assigneeId': assigneeId,
        'search': search,
      },
    ) as Map<String, dynamic>;
    return (res['data'] as List<dynamic>? ?? const [])
        .map((e) => TaskDto.fromJson(Map<String, dynamic>.from(e as Map)))
        .toList();
  }

  Future<TaskDto> create(
    String projectId, {
    required String title,
    String? description,
    String? assigneeId,
    String? priority,
    String? startDate,
    String? dueDate,
  }) async {
    final res = await _client.post(
      ApiEndpoints.projectTasks(projectId),
      data: {
        'title': title,
        if (description != null) 'description': description,
        if (assigneeId != null && assigneeId.isNotEmpty) 'assigneeId': assigneeId,
        if (priority != null && priority.isNotEmpty) 'priority': priority,
        if (startDate != null && startDate.isNotEmpty) 'startDate': startDate,
        if (dueDate != null && dueDate.isNotEmpty) 'dueDate': dueDate,
      },
    ) as Map<String, dynamic>;
    return TaskDto.fromJson(Map<String, dynamic>.from(res['data'] as Map));
  }

  Future<TaskDto> update(
    String taskId, {
    required String title,
    String? description,
    String? assigneeId,
    String? priority,
    String? startDate,
    String? dueDate,
  }) async {
    final res = await _client.put(
      ApiEndpoints.taskById(taskId),
      data: {
        'title': title,
        if (description != null) 'description': description,
        if (assigneeId != null && assigneeId.isNotEmpty) 'assigneeId': assigneeId,
        if (priority != null && priority.isNotEmpty) 'priority': priority,
        if (startDate != null && startDate.isNotEmpty) 'startDate': startDate,
        if (dueDate != null && dueDate.isNotEmpty) 'dueDate': dueDate,
      },
    ) as Map<String, dynamic>;
    return TaskDto.fromJson(Map<String, dynamic>.from(res['data'] as Map));
  }

  Future<TaskDto> updateStatus(
    String taskId, {
    required String status,
    int? version,
    String? note,
  }) async {
    final res = await _client.patch(
      ApiEndpoints.taskStatus(taskId),
      data: {
        'status': status,
        if (version != null) 'version': version,
        if (note != null && note.trim().isNotEmpty) 'note': note.trim(),
      },
    ) as Map<String, dynamic>;
    return TaskDto.fromJson(Map<String, dynamic>.from(res['data'] as Map));
  }

  Future<List<TaskHistoryDto>> history(String taskId) async {
    final res = await _client.get(ApiEndpoints.taskHistory(taskId)) as Map<String, dynamic>;
    return (res['data'] as List<dynamic>? ?? const [])
        .map((e) => TaskHistoryDto.fromJson(Map<String, dynamic>.from(e as Map)))
        .toList();
  }
}

class SystemRepository {
  final ApiClient _client;
  SystemRepository(this._client);

  Future<PagedResponse<AuditLogDto>> auditLogs({
    int page = 1,
    int pageSize = 20,
    String? action,
    String? entityType,
  }) async {
    final res = await _client.get(
      ApiEndpoints.auditLogs,
      queryParameters: {
        'page': page,
        'pageSize': pageSize,
        'action': action,
        'entityType': entityType,
      },
    ) as Map<String, dynamic>;
    final list = (res['data'] as List<dynamic>? ?? const [])
        .map((e) => AuditLogDto.fromJson(Map<String, dynamic>.from(e as Map)))
        .toList();
    final meta = PaginationMeta.fromJson(Map<String, dynamic>.from(res['meta'] as Map? ?? const {}));
    return PagedResponse(data: list, meta: meta);
  }

  Future<List<SystemSettingDto>> listSettings() async {
    final res = await _client.get(ApiEndpoints.systemSettings) as Map<String, dynamic>;
    return (res['data'] as List<dynamic>? ?? const [])
        .map((e) => SystemSettingDto.fromJson(Map<String, dynamic>.from(e as Map)))
        .toList();
  }

  Future<SystemSettingDto> updateSetting(String key, String value) async {
    final res = await _client.put(
      ApiEndpoints.systemSettings,
      data: {'key': key, 'value': value},
    ) as Map<String, dynamic>;
    return SystemSettingDto.fromJson(Map<String, dynamic>.from(res['data'] as Map));
  }
}

final dashboardRepositoryProvider = Provider<DashboardRepository>((ref) => DashboardRepository(ref.watch(apiClientProvider)));
final userRepositoryProvider = Provider<UserRepository>((ref) => UserRepository(ref.watch(apiClientProvider)));
final roleRepositoryProvider = Provider<RoleRepository>((ref) => RoleRepository(ref.watch(apiClientProvider)));
final projectRepositoryProvider = Provider<ProjectRepository>((ref) => ProjectRepository(ref.watch(apiClientProvider)));
final taskRepositoryProvider = Provider<TaskRepository>((ref) => TaskRepository(ref.watch(apiClientProvider)));
final systemRepositoryProvider = Provider<SystemRepository>((ref) => SystemRepository(ref.watch(apiClientProvider)));
