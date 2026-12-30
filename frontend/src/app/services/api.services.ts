import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import {
  AdminDashboardDto,
  ApiEnvelope,
  AssignableMemberDto,
  AuditLogDto,
  EmployeeDashboardDto,
  ManagerDashboardDto,
  PermissionDto,
  ProjectDto,
  ProjectMemberDto,
  ProjectMemberStatsResponse,
  RoleDto,
  SuperAdminDashboardDto,
  SystemSettingDto,
  TaskDto,
  TaskHistoryDto,
  TaskStatus,
  UserDto,
} from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class DashboardApiService {
  private readonly http = inject(HttpClient);

  superAdmin(): Observable<SuperAdminDashboardDto> {
    return this.http.get<ApiEnvelope<SuperAdminDashboardDto>>('/api/dashboard/super-admin').pipe(map((r) => r.data));
  }

  admin(): Observable<AdminDashboardDto> {
    return this.http.get<ApiEnvelope<AdminDashboardDto>>('/api/dashboard/admin').pipe(map((r) => r.data));
  }

  manager(): Observable<ManagerDashboardDto> {
    return this.http.get<ApiEnvelope<ManagerDashboardDto>>('/api/dashboard/manager').pipe(map((r) => r.data));
  }

  employee(): Observable<EmployeeDashboardDto> {
    return this.http.get<ApiEnvelope<EmployeeDashboardDto>>('/api/dashboard/employee').pipe(map((r) => r.data));
  }
}

@Injectable({ providedIn: 'root' })
export class UserApiService {
  private readonly http = inject(HttpClient);

  list(opts: { page?: number; pageSize?: number; search?: string; role?: string; isActive?: string } = {}): Observable<ApiEnvelope<UserDto[]>> {
    let params = new HttpParams()
      .set('page', String(opts.page ?? 1))
      .set('pageSize', String(opts.pageSize ?? 20));
    if (opts.search?.trim()) params = params.set('search', opts.search.trim());
    if (opts.role?.trim()) params = params.set('role', opts.role.trim());
    if (opts.isActive === 'true' || opts.isActive === 'false') params = params.set('isActive', opts.isActive);
    return this.http.get<ApiEnvelope<UserDto[]>>('/api/users', { params });
  }

  create(payload: { email: string; fullName: string; password: string; roles: string[] }): Observable<UserDto> {
    return this.http.post<ApiEnvelope<UserDto>>('/api/users', payload).pipe(map((r) => r.data));
  }

  update(id: string, payload: { fullName: string; isActive?: boolean }): Observable<UserDto> {
    return this.http.put<ApiEnvelope<UserDto>>(`/api/users/${id}`, payload).pipe(map((r) => r.data));
  }

  updateRoles(id: string, roles: string[]): Observable<UserDto> {
    return this.http.patch<ApiEnvelope<UserDto>>(`/api/users/${id}/roles`, { roles }).pipe(map((r) => r.data));
  }

  deactivate(id: string): Observable<void> {
    return this.http.delete(`/api/users/${id}`).pipe(map(() => void 0));
  }

  deletePermanent(id: string): Observable<void> {
    return this.http.delete(`/api/users/${id}/permanent`).pipe(map(() => void 0));
  }

  listAssignableMembers(): Observable<AssignableMemberDto[]> {
    return this.http
      .get<ApiEnvelope<AssignableMemberDto[]>>('/api/users/assignable-members')
      .pipe(map((r) => r.data));
  }
}

@Injectable({ providedIn: 'root' })
export class RoleApiService {
  private readonly http = inject(HttpClient);

  list(): Observable<RoleDto[]> {
    return this.http.get<ApiEnvelope<RoleDto[]>>('/api/roles').pipe(map((r) => r.data));
  }

  listPermissions(): Observable<PermissionDto[]> {
    return this.http.get<ApiEnvelope<PermissionDto[]>>('/api/permissions').pipe(map((r) => r.data));
  }

  create(payload: { code: string; name: string; description?: string; permissionCodes: string[] }): Observable<RoleDto> {
    return this.http.post<ApiEnvelope<RoleDto>>('/api/roles', payload).pipe(map((r) => r.data));
  }

  update(id: string, payload: { name: string; description?: string; permissionCodes: string[] }): Observable<RoleDto> {
    return this.http.put<ApiEnvelope<RoleDto>>(`/api/roles/${id}`, payload).pipe(map((r) => r.data));
  }
}

@Injectable({ providedIn: 'root' })
export class ProjectApiService {
  private readonly http = inject(HttpClient);

  list(opts: { page?: number; pageSize?: number; search?: string; status?: string; approvalStatus?: string } = {}): Observable<ApiEnvelope<ProjectDto[]>> {
    let params = new HttpParams()
      .set('page', String(opts.page ?? 1))
      .set('pageSize', String(opts.pageSize ?? 20));
    if (opts.search?.trim()) params = params.set('search', opts.search.trim());
    if (opts.status?.trim()) params = params.set('status', opts.status.trim());
    if (opts.approvalStatus?.trim()) params = params.set('approvalStatus', opts.approvalStatus.trim());
    return this.http.get<ApiEnvelope<ProjectDto[]>>('/api/projects', { params });
  }

  getById(id: string): Observable<ProjectDto> {
    return this.http.get<ApiEnvelope<ProjectDto>>(`/api/projects/${id}`).pipe(map((r) => r.data));
  }

  create(payload: {
    name: string;
    description?: string;
    startDate?: string | null;
    endDate?: string | null;
    managerId?: string | null;
    status?: string;
    memberIds?: string[];
  }): Observable<ProjectDto> {
    return this.http.post<ApiEnvelope<ProjectDto>>('/api/projects', payload).pipe(map((r) => r.data));
  }

  update(id: string, payload: {
    name: string;
    description?: string;
    startDate?: string | null;
    endDate?: string | null;
    status?: string;
  }): Observable<ProjectDto> {
    return this.http.put<ApiEnvelope<ProjectDto>>(`/api/projects/${id}`, payload).pipe(map((r) => r.data));
  }

  assignManager(id: string, managerId: string): Observable<ProjectDto> {
    return this.http.patch<ApiEnvelope<ProjectDto>>(`/api/projects/${id}/manager`, { managerId }).pipe(map((r) => r.data));
  }

  listMembers(id: string): Observable<ProjectMemberDto[]> {
    return this.http.get<ApiEnvelope<ProjectMemberDto[]>>(`/api/projects/${id}/members`).pipe(map((r) => r.data));
  }

  addMember(id: string, userId: string): Observable<ProjectMemberDto[]> {
    return this.http.post<ApiEnvelope<ProjectMemberDto[]>>(`/api/projects/${id}/members`, { userId }).pipe(map((r) => r.data));
  }

  removeMember(id: string, userId: string): Observable<void> {
    return this.http.delete(`/api/projects/${id}/members/${userId}`).pipe(map(() => void 0));
  }

  getMemberStats(id: string): Observable<ProjectMemberStatsResponse> {
    return this.http
      .get<ApiEnvelope<ProjectMemberStatsResponse>>(`/api/projects/${id}/member-stats`)
      .pipe(map((r) => r.data));
  }

  approve(id: string): Observable<ProjectDto> {
    return this.http.patch<ApiEnvelope<ProjectDto>>(`/api/projects/${id}/approve`, {}).pipe(map((r) => r.data));
  }

  reject(id: string, reason?: string): Observable<ProjectDto> {
    return this.http
      .patch<ApiEnvelope<ProjectDto>>(`/api/projects/${id}/reject`, { reason: reason || null })
      .pipe(map((r) => r.data));
  }

  delete(id: string): Observable<void> {
    return this.http.delete(`/api/projects/${id}`).pipe(map(() => void 0));
  }
}

@Injectable({ providedIn: 'root' })
export class TaskApiService {
  private readonly http = inject(HttpClient);

  listByProject(projectId: string, opts: { status?: string; priority?: string; assigneeId?: string; search?: string } = {}): Observable<TaskDto[]> {
    let params = new HttpParams();
    if (opts.status?.trim()) params = params.set('status', opts.status.trim());
    if (opts.priority?.trim()) params = params.set('priority', opts.priority.trim());
    if (opts.assigneeId?.trim()) params = params.set('assigneeId', opts.assigneeId.trim());
    if (opts.search?.trim()) params = params.set('search', opts.search.trim());
    return this.http.get<ApiEnvelope<TaskDto[]>>(`/api/projects/${projectId}/tasks`, { params }).pipe(map((r) => r.data));
  }

  create(projectId: string, payload: {
    title: string;
    description?: string;
    assigneeId?: string | null;
    priority?: string;
    startDate?: string | null;
    dueDate?: string | null;
  }): Observable<TaskDto> {
    return this.http.post<ApiEnvelope<TaskDto>>(`/api/projects/${projectId}/tasks`, payload).pipe(map((r) => r.data));
  }

  update(taskId: string, payload: {
    title: string;
    description?: string;
    assigneeId?: string | null;
    priority?: string;
    startDate?: string | null;
    dueDate?: string | null;
  }): Observable<TaskDto> {
    return this.http.put<ApiEnvelope<TaskDto>>(`/api/tasks/${taskId}`, payload).pipe(map((r) => r.data));
  }

  updateStatus(taskId: string, status: TaskStatus, version?: number, note?: string): Observable<TaskDto> {
    return this.http
      .patch<ApiEnvelope<TaskDto>>(`/api/tasks/${taskId}/status`, { status, version, note })
      .pipe(map((r) => r.data));
  }

  history(taskId: string): Observable<TaskHistoryDto[]> {
    return this.http.get<ApiEnvelope<TaskHistoryDto[]>>(`/api/tasks/${taskId}/history`).pipe(map((r) => r.data));
  }
}

@Injectable({ providedIn: 'root' })
export class SystemApiService {
  private readonly http = inject(HttpClient);

  auditLogs(page = 1, pageSize = 25, action = ''): Observable<ApiEnvelope<AuditLogDto[]>> {
    let params = new HttpParams().set('page', String(page)).set('pageSize', String(pageSize));
    if (action.trim()) params = params.set('action', action.trim());
    return this.http.get<ApiEnvelope<AuditLogDto[]>>('/api/audit-logs', { params });
  }

  listSettings(): Observable<SystemSettingDto[]> {
    return this.http.get<ApiEnvelope<SystemSettingDto[]>>('/api/system/settings').pipe(map((r) => r.data));
  }

  updateSetting(key: string, value: string): Observable<SystemSettingDto> {
    return this.http.put<ApiEnvelope<SystemSettingDto>>('/api/system/settings', { key, value }).pipe(map((r) => r.data));
  }
}
