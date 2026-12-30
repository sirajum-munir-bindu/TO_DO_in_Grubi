import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { extractApiErrorMessage } from '../../core/auth.interceptor';
import { ToastService } from '../../core/toast.service';
import { AssignableMemberDto, PaginationMeta, ProjectDto, UserDto } from '../../models/api.models';
import { ProjectApiService, UserApiService } from '../../services/api.services';
import { ConfirmDialogComponent } from '../../shared/confirm-dialog.component';

@Component({
  selector: 'app-projects-list',
  standalone: true,
  imports: [RouterLink, ReactiveFormsModule, FormsModule, DatePipe, ConfirmDialogComponent],
  template: `
    <div class="page-header">
      <div>
        <h1 class="page-title">Projects</h1>
        <p class="page-subtitle">Browse projects, assign team members, track approval &amp; launch Kanban boards</p>
      </div>
      @if (auth.hasPermission('projects:create')) {
        <button type="button" class="btn btn-primary" (click)="openCreate()">+ New Project</button>
      }
    </div>

    <div class="card">
      <div class="toolbar">
        <input class="input" placeholder="Search projects..." [(ngModel)]="search" (keyup.enter)="load(1)" />
        <select class="select" [(ngModel)]="statusFilter" (change)="load(1)">
          <option value="">All statuses</option>
          <option value="PLANNING">Planning</option>
          <option value="ACTIVE">Active</option>
          <option value="ON_HOLD">On Hold</option>
          <option value="COMPLETED">Completed</option>
          <option value="ARCHIVED">Archived</option>
        </select>
        @if (auth.hasRole('ADMIN') || auth.hasRole('PROJECT_MANAGER')) {
          <select class="select" [(ngModel)]="approvalFilter" (change)="load(1)">
            <option value="">All approvals</option>
            <option value="PENDING_APPROVAL">Pending Approval</option>
            <option value="APPROVED">Approved</option>
            <option value="REJECTED">Rejected</option>
          </select>
        }
        <button type="button" class="btn btn-secondary" (click)="load(1)">Filter</button>
      </div>

      @if (loading()) {
        <p style="color: var(--text-muted)">Loading projects...</p>
      } @else if (projects().length === 0) {
        <div class="empty-state">
          <h4>No projects found</h4>
          <p>
            @if (auth.hasRole('ADMIN') || auth.hasRole('PROJECT_MANAGER')) {
              Create a project or adjust your filters.
            } @else {
              Approved projects you are assigned to will appear here.
            }
          </p>
        </div>
      } @else {
        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>Project</th>
                <th>Manager</th>
                <th>Approval</th>
                <th>Status</th>
                <th>Timeline</th>
                <th>Members</th>
                <th style="min-width:120px">Progress</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              @for (p of projects(); track p.id) {
                <tr>
                  <td>
                    <a [routerLink]="['/projects', p.id]"><strong>{{ p.name }}</strong></a>
                    <div style="font-size:12px;color:var(--text-muted)">{{ p.description || '—' }}</div>
                  </td>
                  <td>{{ p.managerName || 'Unassigned' }}</td>
                  <td>
                    <span
                      class="badge"
                      [class.badge-success]="p.approvalStatus === 'APPROVED'"
                      [class.badge-warning]="p.approvalStatus === 'PENDING_APPROVAL'"
                      [class.badge-danger]="p.approvalStatus === 'REJECTED'"
                    >
                      {{ formatApproval(p.approvalStatus) }}
                    </span>
                  </td>
                  <td><span class="badge badge-info">{{ p.status }}</span></td>
                  <td style="font-size:12px">
                    {{ p.startDate ? (p.startDate | date: 'mediumDate') : '—' }} →
                    {{ p.endDate ? (p.endDate | date: 'mediumDate') : '—' }}
                  </td>
                  <td>{{ p.memberCount }}</td>
                  <td>
                    <div style="display:flex;align-items:center;gap:6px">
                      <div class="progress-track"><div class="progress-fill" [style.width.%]="p.progressPercent"></div></div>
                      <span style="font-size:12px">{{ p.progressPercent }}%</span>
                    </div>
                  </td>
                  <td>
                    <div style="display:flex;gap:6px;flex-wrap:wrap">
                      @if (auth.hasRole('ADMIN') && p.approvalStatus === 'PENDING_APPROVAL') {
                        <button type="button" class="btn btn-primary btn-sm" (click)="approve(p)">Approve</button>
                      }
                      <a [routerLink]="['/projects', p.id]" class="btn btn-secondary btn-sm">Details</a>
                      <a [routerLink]="['/projects', p.id, 'kanban']" class="btn btn-secondary btn-sm">Kanban</a>
                      @if (canDelete(p)) {
                        <button type="button" class="btn btn-danger btn-sm" (click)="projectToDelete.set(p)">Delete</button>
                      }
                    </div>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
        @if (meta(); as m) {
          <div class="pagination">
            <span>Page {{ m.page }} of {{ m.totalPages }} ({{ m.total }} projects)</span>
            <div style="display:flex;gap:6px">
              <button type="button" class="btn btn-secondary btn-sm" [disabled]="m.page <= 1" (click)="load(m.page - 1)">Prev</button>
              <button type="button" class="btn btn-secondary btn-sm" [disabled]="m.page >= m.totalPages" (click)="load(m.page + 1)">Next</button>
            </div>
          </div>
        }
      }
    </div>

    @if (createOpen()) {
      <div class="modal-backdrop" (click)="createOpen.set(false)">
        <div class="modal-panel" (click)="$event.stopPropagation()">
          <div class="modal-header">
            <h3>Create Project</h3>
            <button type="button" class="btn btn-ghost btn-sm" (click)="createOpen.set(false)">✕</button>
          </div>
          @if (!auth.hasRole('ADMIN')) {
            <div class="approval-note">
              This project will start as <strong>Pending Approval</strong>. You can add members and assign tasks right away; members will see the project once an Admin approves it.
            </div>
          }
          <form [formGroup]="form" (ngSubmit)="submitCreate()">
            <div class="form-field">
              <label>Project Name</label>
              <input class="input" formControlName="name" placeholder="Platform Redesign" />
            </div>
            <div class="form-field">
              <label>Description</label>
              <textarea class="textarea" formControlName="description" placeholder="Objectives and scope..."></textarea>
            </div>
            <div class="form-grid">
              <div class="form-field">
                <label>Start Date</label>
                <input class="input" type="date" formControlName="startDate" />
              </div>
              <div class="form-field">
                <label>End Date</label>
                <input class="input" type="date" formControlName="endDate" />
              </div>
            </div>
            <div class="form-grid">
              <div class="form-field">
                <label>Status</label>
                <select class="select" formControlName="status">
                  <option value="PLANNING">Planning</option>
                  <option value="ACTIVE">Active</option>
                  <option value="ON_HOLD">On Hold</option>
                </select>
              </div>
              @if (auth.hasRole('ADMIN')) {
                <div class="form-field">
                  <label>Assign Project Manager</label>
                  <select class="select" formControlName="managerId">
                    <option value="">Unassigned</option>
                    @for (m of managers(); track m.id) {
                      <option [value]="m.id">{{ m.fullName }} ({{ m.email }})</option>
                    }
                  </select>
                </div>
              }
            </div>
            @if (assignableMembers().length > 0) {
              <div class="form-field">
                <label>Add Team Members ({{ selectedMemberIds().size }} selected)</label>
                <div class="member-checklist">
                  @for (u of assignableMembers(); track u.id) {
                    <label class="member-option">
                      <input
                        type="checkbox"
                        [checked]="selectedMemberIds().has(u.id)"
                        (change)="toggleMember(u.id)"
                      />
                      <span><strong>{{ u.fullName }}</strong> <small style="color:var(--text-muted)">{{ u.email }}</small></span>
                    </label>
                  }
                </div>
              </div>
            }
            <div class="modal-footer">
              <button type="button" class="btn btn-secondary" (click)="createOpen.set(false)">Cancel</button>
              <button type="submit" class="btn btn-primary" [disabled]="form.invalid || saving()">
                {{ saving() ? 'Creating...' : 'Create Project' }}
              </button>
            </div>
          </form>
        </div>
      </div>
    }

    <app-confirm-dialog
      [open]="projectToDelete() !== null"
      title="Delete Project"
      [message]="'Permanently delete project ' + (projectToDelete()?.name || '') + ' along with all its tasks, task history, and team memberships? This cannot be undone.'"
      confirmLabel="Delete Project"
      (confirmed)="confirmDelete()"
      (cancelled)="projectToDelete.set(null)"
    />
  `,
  styles: [`
    .approval-note {
      background: var(--warning-soft);
      border: 1px solid #fde68a;
      color: #92400e;
      font-size: 12.5px;
      padding: 9px 12px;
      border-radius: var(--radius-sm);
      margin-bottom: 14px;
    }
    .member-checklist {
      max-height: 150px;
      overflow-y: auto;
      border: 1px solid var(--border-strong);
      border-radius: var(--radius-sm);
      padding: 6px 10px;
      display: flex;
      flex-direction: column;
      gap: 6px;
      background: var(--bg-subtle);
    }
    .member-option {
      display: flex;
      align-items: center;
      gap: 8px;
      font-size: 13px;
      font-weight: 400;
      cursor: pointer;
    }
  `],
})
export class ProjectsListComponent implements OnInit {
  readonly auth = inject(AuthService);
  private readonly projectApi = inject(ProjectApiService);
  private readonly userApi = inject(UserApiService);
  private readonly toast = inject(ToastService);
  private readonly fb = inject(FormBuilder);

  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly projects = signal<ProjectDto[]>([]);
  readonly managers = signal<UserDto[]>([]);
  readonly assignableMembers = signal<AssignableMemberDto[]>([]);
  readonly selectedMemberIds = signal<Set<string>>(new Set());
  readonly meta = signal<PaginationMeta | null>(null);
  readonly createOpen = signal(false);
  readonly projectToDelete = signal<ProjectDto | null>(null);

  search = '';
  statusFilter = '';
  approvalFilter = '';

  readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required]],
    description: [''],
    startDate: [''],
    endDate: [''],
    status: ['PLANNING'],
    managerId: [''],
  });

  ngOnInit(): void {
    this.load(1);
    if (this.auth.hasPermission('projects:manage_members')) {
      this.userApi.listAssignableMembers().subscribe({
        next: (list) => this.assignableMembers.set(list),
      });
    }
    if (this.auth.hasRole('ADMIN')) {
      this.userApi.list({ page: 1, pageSize: 100, role: 'PROJECT_MANAGER', isActive: 'true' }).subscribe({
        next: (r) => this.managers.set(r.data),
      });
    }
  }

  load(page: number): void {
    this.loading.set(true);
    this.projectApi
      .list({ page, pageSize: 15, search: this.search, status: this.statusFilter, approvalStatus: this.approvalFilter })
      .subscribe({
        next: (res) => {
          this.projects.set(res.data);
          this.meta.set(res.meta ?? null);
          this.loading.set(false);
        },
        error: (err) => {
          this.toast.error('Failed to load projects', extractApiErrorMessage(err));
          this.loading.set(false);
        },
      });
  }

  formatApproval(status: string): string {
    return status.replace(/_/g, ' ');
  }

  toggleMember(userId: string): void {
    const next = new Set(this.selectedMemberIds());
    if (next.has(userId)) next.delete(userId);
    else next.add(userId);
    this.selectedMemberIds.set(next);
  }

  openCreate(): void {
    this.form.reset({ name: '', description: '', startDate: '', endDate: '', status: 'PLANNING', managerId: '' });
    this.selectedMemberIds.set(new Set());
    this.createOpen.set(true);
  }

  submitCreate(): void {
    if (this.form.invalid) return;
    this.saving.set(true);
    const v = this.form.getRawValue();
    this.projectApi
      .create({
        name: v.name,
        description: v.description,
        startDate: v.startDate || null,
        endDate: v.endDate || null,
        status: v.status,
        managerId: v.managerId || null,
        memberIds: Array.from(this.selectedMemberIds()),
      })
      .subscribe({
        next: (created) => {
          this.saving.set(false);
          this.createOpen.set(false);
          const msg =
            created.approvalStatus === 'PENDING_APPROVAL'
              ? `${v.name} submitted for Admin approval.`
              : `${v.name} created and approved.`;
          this.toast.success('Project created', msg);
          this.load(1);
        },
        error: (err) => {
          this.saving.set(false);
          this.toast.error('Failed to create project', extractApiErrorMessage(err));
        },
      });
  }

  approve(p: ProjectDto): void {
    this.projectApi.approve(p.id).subscribe({
      next: () => {
        this.toast.success('Project approved', `${p.name} is now visible to assigned members.`);
        this.load(this.meta()?.page ?? 1);
      },
      error: (err) => this.toast.error('Approval failed', extractApiErrorMessage(err)),
    });
  }

  canDelete(p: ProjectDto): boolean {
    const u = this.auth.user();
    if (!u) return false;
    return u.roles.includes('SUPER_ADMIN') || u.roles.includes('ADMIN') || p.managerId === u.id;
  }

  confirmDelete(): void {
    const target = this.projectToDelete();
    if (!target) return;
    this.projectApi.delete(target.id).subscribe({
      next: () => {
        this.projectToDelete.set(null);
        this.toast.success('Project deleted', `${target.name} has been permanently removed.`);
        this.load(this.meta()?.page ?? 1);
      },
      error: (err) => {
        this.projectToDelete.set(null);
        this.toast.error('Could not delete project', extractApiErrorMessage(err));
      },
    });
  }
}
