import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { extractApiErrorMessage } from '../../core/auth.interceptor';
import { ToastService } from '../../core/toast.service';
import { AssignableMemberDto, ProjectDto, ProjectMemberDto, ProjectMemberStatsResponse, TaskDto, UserDto } from '../../models/api.models';
import { ProjectApiService, TaskApiService, UserApiService } from '../../services/api.services';
import { ConfirmDialogComponent } from '../../shared/confirm-dialog.component';
import { MemberStatsTableComponent } from '../../shared/member-stats-table.component';

@Component({
  selector: 'app-project-detail',
  standalone: true,
  imports: [RouterLink, ReactiveFormsModule, FormsModule, DatePipe, ConfirmDialogComponent, MemberStatsTableComponent],
  template: `
    @if (loading()) {
      <div class="card">Loading project...</div>
    } @else if (project(); as p) {
      <div class="page-header">
        <div>
          <a routerLink="/projects" style="font-size:12.5px">← Back to Projects</a>
          <h1 class="page-title" style="margin-top:4px">{{ p.name }}</h1>
          <p class="page-subtitle">{{ p.description || 'No description provided.' }}</p>
        </div>
        <div style="display:flex;gap:8px;flex-wrap:wrap">
          @if (auth.hasRole('ADMIN') && p.approvalStatus !== 'APPROVED') {
            <button type="button" class="btn btn-primary" (click)="approveProject()">Approve Project</button>
          }
          @if (auth.hasRole('ADMIN') && p.approvalStatus === 'PENDING_APPROVAL') {
            <button type="button" class="btn btn-danger" (click)="rejectModalOpen.set(true)">Reject</button>
          }
          <a [routerLink]="['/projects', p.id, 'kanban']" class="btn btn-secondary">Open Kanban Board</a>
          @if (canCreateTask()) {
            <button type="button" class="btn btn-primary" (click)="openTaskModal()">+ New Task</button>
          }
          @if (canManageProject()) {
            <button type="button" class="btn btn-danger" (click)="deleteModalOpen.set(true)">Delete Project</button>
          }
        </div>
      </div>

      @if (p.approvalStatus === 'PENDING_APPROVAL') {
        <div class="approval-banner banner-pending">
          <strong>Pending Admin Approval:</strong> You can add team members and assign tasks now. Assigned members will see this project once an Admin approves it.
        </div>
      } @else if (p.approvalStatus === 'REJECTED') {
        <div class="approval-banner banner-rejected">
          <strong>Project Rejected:</strong> {{ p.rejectionReason || 'No reason provided.' }} — Hidden from assigned members until approved.
        </div>
      } @else if (p.approvedAt) {
        <div class="approval-banner banner-approved">
          <strong>Approved</strong>{{ p.approvedByName ? ' by ' + p.approvedByName : '' }} on {{ p.approvedAt | date: 'mediumDate' }} — Visible to all assigned members.
        </div>
      }

      <div class="stats-grid">
        <div class="stat-card">
          <span class="stat-label">Status</span>
          <span class="stat-value" style="font-size:20px">{{ p.status }}</span>
          <span class="stat-hint">Manager: {{ p.managerName || 'Unassigned' }}</span>
        </div>
        <div class="stat-card">
          <span class="stat-label">Members</span>
          <span class="stat-value">{{ members().length }}</span>
          <span class="stat-hint">Assigned via project_members</span>
        </div>
        <div class="stat-card">
          <span class="stat-label">Tasks</span>
          <span class="stat-value">{{ p.taskCounts.total }}</span>
          <span class="stat-hint">{{ p.taskCounts.todo }} To Do · {{ p.taskCounts.doing }} Doing · {{ p.taskCounts.done }} Done</span>
        </div>
        <div class="stat-card">
          <span class="stat-label">Completion</span>
          <span class="stat-value">{{ p.progressPercent }}%</span>
          <div class="progress-track" style="margin-top:6px"><div class="progress-fill" [style.width.%]="p.progressPercent"></div></div>
        </div>
      </div>

      <div class="detail-grid">
        <div class="card">
          <div class="page-header" style="margin-bottom:12px">
            <h3>Team Members</h3>
          </div>
          @if (canManageProject() && availableUsers().length > 0) {
            <div style="display:flex;gap:8px;margin-bottom:14px">
              <select class="select" style="flex:1" [(ngModel)]="selectedMemberId">
                <option value="">Select user to add...</option>
                @for (u of availableUsers(); track u.id) {
                  <option [value]="u.id">{{ u.fullName }} ({{ u.email }})</option>
                }
              </select>
              <button type="button" class="btn btn-primary btn-sm" [disabled]="!selectedMemberId" (click)="addMember()">Add</button>
            </div>
          }
          @if (members().length === 0) {
            <div class="empty-state"><h4>No members assigned</h4></div>
          } @else {
            <div style="display:flex;flex-direction:column;gap:8px">
              @for (m of members(); track m.userId) {
                <div class="member-row">
                  <div>
                    <strong>{{ m.fullName }}</strong>
                    <div style="font-size:12px;color:var(--text-muted)">{{ m.email }}</div>
                  </div>
                  @if (canManageProject()) {
                    <button type="button" class="btn btn-ghost btn-sm" style="color:var(--danger)" (click)="memberToRemove.set(m)">Remove</button>
                  }
                </div>
              }
            </div>
          }

          @if (auth.hasRole('ADMIN') && managers().length > 0) {
            <div style="margin-top:18px;padding-top:14px;border-top:1px solid var(--border-color)">
              <label style="font-size:12px;font-weight:600;color:var(--text-secondary);display:block;margin-bottom:6px">Assign Project Manager</label>
              <div style="display:flex;gap:8px">
                <select class="select" style="flex:1" [(ngModel)]="selectedManagerId">
                  <option value="">Select manager...</option>
                  @for (mg of managers(); track mg.id) {
                    <option [value]="mg.id">{{ mg.fullName }}</option>
                  }
                </select>
                <button type="button" class="btn btn-secondary btn-sm" [disabled]="!selectedManagerId" (click)="assignManager()">Assign</button>
              </div>
            </div>
          }
        </div>

        <div class="card">
          <div class="page-header" style="margin-bottom:12px">
            <h3>Project Tasks</h3>
            <a [routerLink]="['/projects', p.id, 'kanban']" class="btn btn-ghost btn-sm">Kanban view →</a>
          </div>
          @if (tasks().length === 0) {
            <div class="empty-state">
              <h4>No tasks yet</h4>
              <p>Create tasks and assign them to project members.</p>
            </div>
          } @else {
            <div class="table-wrap">
              <table class="data-table">
                <thead>
                  <tr>
                    <th>Title</th>
                    <th>Assignee</th>
                    <th>Priority</th>
                    <th>Status</th>
                    <th>Due</th>
                  </tr>
                </thead>
                <tbody>
                  @for (t of tasks(); track t.id) {
                    <tr>
                      <td><strong>{{ t.title }}</strong></td>
                      <td>{{ t.assigneeName || 'Unassigned' }}</td>
                      <td>
                        <span class="badge" [class.badge-danger]="t.priority === 'URGENT'" [class.badge-warning]="t.priority === 'HIGH'" [class.badge-info]="t.priority === 'MEDIUM'" [class.badge-neutral]="t.priority === 'LOW'">
                          {{ t.priority }}
                        </span>
                      </td>
                      <td>
                        <span class="badge" [class.badge-success]="t.status === 'DONE'" [class.badge-brand]="t.status === 'DOING'" [class.badge-neutral]="t.status === 'TODO'">
                          {{ t.status }}
                        </span>
                      </td>
                      <td>{{ t.dueDate ? (t.dueDate | date: 'mediumDate') : '—' }}</td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          }
        </div>
      </div>

      @if (canManageProject()) {
        <div class="card" style="margin-top: 20px">
          <div class="page-header" style="margin-bottom: 12px">
            <div>
              <h3>Team Member Statistics</h3>
              <p class="page-subtitle">Per-member task breakdown, pending work, overdue items, and completion rate</p>
            </div>
            <button type="button" class="btn btn-secondary btn-sm" (click)="loadMemberStats()">Refresh Stats</button>
          </div>
          <app-member-stats-table
            [stats]="memberStats()"
            [loading]="statsLoading()"
            [error]="statsError()"
          />
        </div>
      }
    }

    @if (taskModalOpen()) {
      <div class="modal-backdrop" (click)="taskModalOpen.set(false)">
        <div class="modal-panel" (click)="$event.stopPropagation()">
          <div class="modal-header">
            <h3>Create Task</h3>
            <button type="button" class="btn btn-ghost btn-sm" (click)="taskModalOpen.set(false)">✕</button>
          </div>
          <form [formGroup]="taskForm" (ngSubmit)="submitTask()">
            <div class="form-field">
              <label>Task Title</label>
              <input class="input" formControlName="title" placeholder="Implement login endpoint" />
            </div>
            <div class="form-field">
              <label>Description</label>
              <textarea class="textarea" formControlName="description"></textarea>
            </div>
            <div class="form-grid">
              <div class="form-field">
                <label>Assignee (Project Member)</label>
                <select class="select" formControlName="assigneeId">
                  <option value="">Unassigned</option>
                  @for (m of members(); track m.userId) {
                    <option [value]="m.userId">{{ m.fullName }}</option>
                  }
                </select>
              </div>
              <div class="form-field">
                <label>Priority</label>
                <select class="select" formControlName="priority">
                  <option value="LOW">Low</option>
                  <option value="MEDIUM">Medium</option>
                  <option value="HIGH">High</option>
                  <option value="URGENT">Urgent</option>
                </select>
              </div>
            </div>
            <div class="form-grid">
              <div class="form-field">
                <label>Start Date</label>
                <input class="input" type="date" formControlName="startDate" />
              </div>
              <div class="form-field">
                <label>Due Date</label>
                <input class="input" type="date" formControlName="dueDate" />
              </div>
            </div>
            <div class="modal-footer">
              <button type="button" class="btn btn-secondary" (click)="taskModalOpen.set(false)">Cancel</button>
              <button type="submit" class="btn btn-primary" [disabled]="taskForm.invalid || saving()">
                {{ saving() ? 'Creating...' : 'Create Task' }}
              </button>
            </div>
          </form>
        </div>
      </div>
    }

    <app-confirm-dialog
      [open]="memberToRemove() !== null"
      title="Remove Project Member"
      [message]="'Remove ' + (memberToRemove()?.fullName || '') + ' from this project?'"
      confirmLabel="Remove"
      (confirmed)="confirmRemoveMember()"
      (cancelled)="memberToRemove.set(null)"
    />

    <app-confirm-dialog
      [open]="deleteModalOpen()"
      title="Delete Project"
      [message]="'Permanently delete project ' + (project()?.name || '') + ' along with all its tasks, task history, and team memberships? This cannot be undone.'"
      confirmLabel="Delete Project"
      (confirmed)="confirmDeleteProject()"
      (cancelled)="deleteModalOpen.set(false)"
    />

    @if (rejectModalOpen()) {
      <div class="modal-backdrop" (click)="rejectModalOpen.set(false)">
        <div class="modal-panel" style="max-width:440px" (click)="$event.stopPropagation()">
          <div class="modal-header">
            <h3>Reject Project</h3>
          </div>
          <div class="form-field">
            <label>Reason (optional)</label>
            <textarea class="textarea" [(ngModel)]="rejectReason" placeholder="Explain what needs adjustment..."></textarea>
          </div>
          <div class="modal-footer">
            <button type="button" class="btn btn-secondary" (click)="rejectModalOpen.set(false)">Cancel</button>
            <button type="button" class="btn btn-danger" (click)="confirmRejectProject()">Reject Project</button>
          </div>
        </div>
      </div>
    }
  `,
  styles: [`
    .approval-banner {
      padding: 11px 15px;
      border-radius: var(--radius-md);
      font-size: 13px;
      margin-bottom: 18px;
      border: 1px solid;
    }
    .banner-pending { background: var(--warning-soft); border-color: #fde68a; color: #92400e; }
    .banner-rejected { background: var(--danger-soft); border-color: #fecaca; color: #991b1b; }
    .banner-approved { background: var(--success-soft); border-color: #a7f3d0; color: #065f46; }
    .detail-grid {
      display: grid;
      grid-template-columns: minmax(280px, 1fr) minmax(360px, 1.8fr);
      gap: 20px;
    }
    .member-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 10px 12px;
      border: 1px solid var(--border-color);
      border-radius: var(--radius-sm);
      background: var(--bg-subtle);
    }
    @media (max-width: 900px) {
      .detail-grid { grid-template-columns: 1fr; }
    }
  `],
})
export class ProjectDetailComponent implements OnInit {
  readonly auth = inject(AuthService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly projectApi = inject(ProjectApiService);
  private readonly taskApi = inject(TaskApiService);
  private readonly userApi = inject(UserApiService);
  private readonly toast = inject(ToastService);
  private readonly fb = inject(FormBuilder);

  projectId = '';
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly project = signal<ProjectDto | null>(null);
  readonly members = signal<ProjectMemberDto[]>([]);
  readonly memberStats = signal<ProjectMemberStatsResponse | null>(null);
  readonly statsLoading = signal(false);
  readonly statsError = signal<string | null>(null);
  readonly tasks = signal<TaskDto[]>([]);
  readonly assignableUsers = signal<AssignableMemberDto[]>([]);
  readonly managers = signal<UserDto[]>([]);
  readonly taskModalOpen = signal(false);
  readonly rejectModalOpen = signal(false);
  readonly deleteModalOpen = signal(false);
  readonly memberToRemove = signal<ProjectMemberDto | null>(null);

  selectedMemberId = '';
  selectedManagerId = '';
  rejectReason = '';

  readonly canManageProject = computed(() => {
    const p = this.project();
    const u = this.auth.user();
    if (!p || !u) return false;
    return u.roles.includes('SUPER_ADMIN') || u.roles.includes('ADMIN') || p.managerId === u.id;
  });

  readonly canCreateTask = computed(() => {
    const p = this.project();
    const u = this.auth.user();
    if (!p || !u) return false;
    return u.roles.includes('SUPER_ADMIN') || p.managerId === u.id;
  });

  readonly availableUsers = computed(() => {
    const memberIds = new Set(this.members().map((m) => m.userId));
    return this.assignableUsers().filter((u) => !memberIds.has(u.id));
  });

  readonly taskForm = this.fb.nonNullable.group({
    title: ['', [Validators.required]],
    description: [''],
    assigneeId: [''],
    priority: ['MEDIUM'],
    startDate: [''],
    dueDate: [''],
  });

  ngOnInit(): void {
    this.projectId = this.route.snapshot.paramMap.get('id') ?? '';
    this.reload();
    if (this.auth.hasPermission('projects:manage_members')) {
      this.userApi.listAssignableMembers().subscribe({
        next: (list) => this.assignableUsers.set(list),
      });
    }
    if (this.auth.hasPermission('users:read_all')) {
      this.userApi.list({ page: 1, pageSize: 100, isActive: 'true' }).subscribe({
        next: (r) => {
          this.managers.set(r.data.filter((u) => u.roles.includes('PROJECT_MANAGER') || u.roles.includes('ADMIN') || u.roles.includes('SUPER_ADMIN')));
        },
      });
    }
  }

  reload(): void {
    this.loading.set(true);
    this.projectApi.getById(this.projectId).subscribe({
      next: (p) => {
        this.project.set(p);
        this.selectedManagerId = p.managerId ?? '';
        this.loading.set(false);
        if (this.canManageProject()) {
          this.loadMemberStats();
        }
      },
      error: (err) => {
        this.toast.error('Failed to load project', extractApiErrorMessage(err));
        this.loading.set(false);
      },
    });
    this.projectApi.listMembers(this.projectId).subscribe({ next: (m) => this.members.set(m) });
    this.taskApi.listByProject(this.projectId).subscribe({ next: (t) => this.tasks.set(t) });
  }

  loadMemberStats(): void {
    this.statsLoading.set(true);
    this.statsError.set(null);
    this.projectApi.getMemberStats(this.projectId).subscribe({
      next: (s) => {
        this.memberStats.set(s);
        this.statsLoading.set(false);
      },
      error: (err) => {
        this.statsError.set(extractApiErrorMessage(err, 'Failed to load team member statistics.'));
        this.statsLoading.set(false);
      },
    });
  }

  addMember(): void {
    if (!this.selectedMemberId) return;
    this.projectApi.addMember(this.projectId, this.selectedMemberId).subscribe({
      next: (m) => {
        this.members.set(m);
        this.selectedMemberId = '';
        this.toast.success('Member added to project');
        this.loadMemberStats();
      },
      error: (err) => this.toast.error('Failed to add member', extractApiErrorMessage(err)),
    });
  }

  confirmRemoveMember(): void {
    const m = this.memberToRemove();
    if (!m) return;
    this.projectApi.removeMember(this.projectId, m.userId).subscribe({
      next: () => {
        this.memberToRemove.set(null);
        this.toast.success('Member removed');
        this.reload();
      },
      error: (err) => {
        this.memberToRemove.set(null);
        this.toast.error('Failed to remove member', extractApiErrorMessage(err));
      },
    });
  }

  assignManager(): void {
    if (!this.selectedManagerId) return;
    this.projectApi.assignManager(this.projectId, this.selectedManagerId).subscribe({
      next: (p) => {
        this.project.set(p);
        this.toast.success('Project Manager updated');
      },
      error: (err) => this.toast.error('Failed to assign manager', extractApiErrorMessage(err)),
    });
  }

  approveProject(): void {
    this.projectApi.approve(this.projectId).subscribe({
      next: (p) => {
        this.project.set(p);
        this.toast.success('Project approved', 'Assigned members can now see this project and its tasks.');
      },
      error: (err) => this.toast.error('Approval failed', extractApiErrorMessage(err)),
    });
  }

  confirmRejectProject(): void {
    this.projectApi.reject(this.projectId, this.rejectReason).subscribe({
      next: (p) => {
        this.project.set(p);
        this.rejectModalOpen.set(false);
        this.rejectReason = '';
        this.toast.info('Project rejected', 'Hidden from assigned members.');
      },
      error: (err) => this.toast.error('Rejection failed', extractApiErrorMessage(err)),
    });
  }

  confirmDeleteProject(): void {
    const name = this.project()?.name || 'Project';
    this.projectApi.delete(this.projectId).subscribe({
      next: () => {
        this.deleteModalOpen.set(false);
        this.toast.success('Project deleted', `${name} has been permanently removed.`);
        this.router.navigate(['/projects']);
      },
      error: (err) => {
        this.deleteModalOpen.set(false);
        this.toast.error('Could not delete project', extractApiErrorMessage(err));
      },
    });
  }

  openTaskModal(): void {
    this.taskForm.reset({ title: '', description: '', assigneeId: '', priority: 'MEDIUM', startDate: '', dueDate: '' });
    this.taskModalOpen.set(true);
  }

  submitTask(): void {
    if (this.taskForm.invalid) return;
    this.saving.set(true);
    const v = this.taskForm.getRawValue();
    this.taskApi
      .create(this.projectId, {
        title: v.title,
        description: v.description,
        assigneeId: v.assigneeId || null,
        priority: v.priority,
        startDate: v.startDate || null,
        dueDate: v.dueDate || null,
      })
      .subscribe({
        next: () => {
          this.saving.set(false);
          this.taskModalOpen.set(false);
          this.toast.success('Task created');
          this.reload();
        },
        error: (err) => {
          this.saving.set(false);
          this.toast.error('Failed to create task', extractApiErrorMessage(err));
        },
      });
  }
}
