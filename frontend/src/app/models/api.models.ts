export type RoleCode = 'SUPER_ADMIN' | 'ADMIN' | 'PROJECT_MANAGER' | 'EMPLOYEE' | string;
export type ProjectStatus = 'PLANNING' | 'ACTIVE' | 'ON_HOLD' | 'COMPLETED' | 'ARCHIVED';
export type ApprovalStatus = 'PENDING_APPROVAL' | 'APPROVED' | 'REJECTED';
export type TaskPriority = 'LOW' | 'MEDIUM' | 'HIGH' | 'URGENT';
export type TaskStatus = 'TODO' | 'DOING' | 'DONE';

export interface ApiEnvelope<T> {
  data: T;
  meta?: PaginationMeta;
}

export interface PaginationMeta {
  page: number;
  pageSize: number;
  total: number;
  totalPages: number;
}

export interface ApiErrorBody {
  error: {
    code: string;
    message: string;
    details?: Record<string, unknown>;
    requestId?: string;
  };
}

export interface UserDto {
  id: string;
  email: string;
  fullName: string;
  isActive: boolean;
  roles: RoleCode[];
  permissions: string[];
  lastLoginAt?: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface AuthTokenResponse {
  accessToken: string;
  tokenType: string;
  expiresInSeconds: number;
  user: UserDto;
}

export interface RoleDto {
  id: string;
  code: string;
  name: string;
  description?: string | null;
  isSystem: boolean;
  permissions: string[];
  createdAt: string;
  updatedAt: string;
}

export interface PermissionDto {
  id: string;
  code: string;
  resource: string;
  action: string;
  description?: string | null;
}

export interface ProjectDto {
  id: string;
  name: string;
  description: string;
  startDate?: string | null;
  endDate?: string | null;
  managerId?: string | null;
  managerName?: string | null;
  status: ProjectStatus;
  approvalStatus: ApprovalStatus;
  approvedBy?: string | null;
  approvedByName?: string | null;
  approvedAt?: string | null;
  rejectionReason?: string | null;
  createdBy: string;
  memberCount: number;
  taskCounts: {
    todo: number;
    doing: number;
    done: number;
    total: number;
  };
  progressPercent: number;
  createdAt: string;
  updatedAt: string;
  archivedAt?: string | null;
}

export interface AssignableMemberDto {
  id: string;
  fullName: string;
  email: string;
  roles: RoleCode[];
}

export interface ProjectMemberDto {
  projectId: string;
  userId: string;
  email: string;
  fullName: string;
  roles: RoleCode[];
  isActive: boolean;
  addedBy: string;
  joinedAt: string;
}

export interface ProjectMemberStatDto {
  userId: string;
  fullName: string;
  email: string;
  roles: RoleCode[];
  isActive: boolean;
  todoCount: number;
  doingCount: number;
  doneCount: number;
  pendingCount: number;
  overdueCount: number;
  totalTasks: number;
  completionPercent: number;
}

export interface ProjectMemberStatsResponse {
  projectId: string;
  projectName: string;
  unassignedTasks: number;
  members: ProjectMemberStatDto[];
}

export interface TaskDto {
  id: string;
  projectId: string;
  projectName: string;
  title: string;
  description: string;
  assigneeId?: string | null;
  assigneeName?: string | null;
  assigneeEmail?: string | null;
  createdBy: string;
  createdByName?: string | null;
  priority: TaskPriority;
  status: TaskStatus;
  startDate?: string | null;
  dueDate?: string | null;
  completedAt?: string | null;
  version: number;
  createdAt: string;
  updatedAt: string;
}

export interface TaskHistoryDto {
  id: string;
  taskId: string;
  projectId: string;
  changedBy: string;
  changedByName?: string | null;
  fromStatus?: string | null;
  toStatus: string;
  note?: string | null;
  changedAt: string;
}

export interface AuditLogDto {
  id: string;
  actorId?: string | null;
  actorEmail?: string | null;
  action: string;
  entityType: string;
  entityId?: string | null;
  metadata: Record<string, unknown>;
  ipAddress?: string | null;
  userAgent?: string | null;
  createdAt: string;
}

export interface SystemSettingDto {
  key: string;
  value: string;
  description?: string | null;
  updatedBy?: string | null;
  updatedAt: string;
}

export interface SuperAdminDashboardDto {
  totalUsers: number;
  totalAdmins: number;
  totalProjectManagers: number;
  totalEmployees: number;
  totalProjects: number;
  pendingApprovalsCount?: number;
  activeProjects: number;
  planningProjects: number;
  completedProjects: number;
  taskCounts: { todo: number; doing: number; done: number };
  recentActivity: AuditLogDto[];
}

export interface AdminDashboardDto {
  totalEmployees: number;
  totalProjectManagers: number;
  totalProjects: number;
  pendingApprovalsCount: number;
  activeProjects: number;
  completedProjects: number;
  pendingApprovals: ProjectDto[];
  projects: ProjectDto[];
}

export interface ManagerDashboardDto {
  myProjectsCount: number;
  totalMembers: number;
  totalTasks: number;
  todoTasks: number;
  doingTasks: number;
  doneTasks: number;
  projects: ProjectDto[];
}

export interface EmployeeDashboardDto {
  myProjectsCount: number;
  assignedTasksCount: number;
  pendingCount?: number;
  todoCount: number;
  doingCount: number;
  doneCount: number;
  projects: ProjectDto[];
  upcomingDeadlines: TaskDto[];
  recentlyUpdated: TaskDto[];
}
