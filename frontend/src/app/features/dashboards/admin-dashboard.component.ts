import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { extractApiErrorMessage } from '../../core/auth.interceptor';
import { ToastService } from '../../core/toast.service';
import { AdminDashboardDto, ProjectDto } from '../../models/api.models';
import { DashboardApiService, ProjectApiService } from '../../services/api.services';

@Component({
  selector: 'app-admin-dashboard',
  standalone: true,
  imports: [RouterLink, FormsModule],
  template: `
    <div class="page-header">
      <div>
        <h1 class="page-title">Admin Dashboard</h1>
        <p class="page-subtitle">Organizational staffing, project approvals, and project progress</p>
      </div>
      <div style="display: flex; gap: 8px">
        <a routerLink="/users" class="btn btn-secondary">Manage Employees &amp; PMs</a>
        <a routerLink="/projects" class="btn btn-primary">View Projects</a>
      </div>
    </div>

    @if (loading()) {
      <div class="card">Loading organizational overview...</div>
    } @else if (error()) {
      <div class="card" style="color: var(--danger)">{{ error() }}</div>
    } @else if (data(); as d) {
      <div class="stats-grid" style="grid-template-columns: repeat(auto-fit, minmax(175px, 1fr))">
        <div class="stat-card" [class.pending-accent]="d.pendingApprovalsCount > 0">
          <span class="stat-label">Pending Approvals</span>
          <span class="stat-value">{{ d.pendingApprovalsCount }}</span>
          <span class="stat-hint">Awaiting Admin sign-off</span>
        </div>
        <div class="stat-card">
          <span class="stat-label">Employees</span>
          <span class="stat-value">{{ d.totalEmployees }}</span>
          <span class="stat-hint">Active team members</span>
        </div>
        <div class="stat-card">
          <span class="stat-label">Project Managers</span>
          <span class="stat-value">{{ d.totalProjectManagers }}</span>
          <span class="stat-hint">Active delivery leads</span>
        </div>
        <div class="stat-card">
          <span class="stat-label">Total Projects</span>
          <span class="stat-value">{{ d.totalProjects }}</span>
          <span class="stat-hint">{{ d.activeProjects }} active</span>
        </div>
        <div class="stat-card">
          <span class="stat-label">Completed</span>
          <span class="stat-value">{{ d.completedProjects }}</span>
          <span class="stat-hint">Delivered projects</span>
        </div>
      </div>

      @if (d.pendingApprovals.length > 0) {
        <div class="card" style="margin-bottom: 20px; border-left: 4px solid var(--warning)">
          <h3 style="margin-bottom: 12px">Projects Waiting for Approval ({{ d.pendingApprovals.length }})</h3>
          <div class="table-wrap">
            <table class="data-table">
              <thead>
                <tr>
                  <th>Project</th>
                  <th>Manager</th>
                  <th>Members</th>
                  <th>Tasks Assigned</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                @for (p of d.pendingApprovals; track p.id) {
                  <tr>
                    <td>
                      <a [routerLink]="['/projects', p.id]"><strong>{{ p.name }}</strong></a>
                      <div style="font-size:12px;color:var(--text-muted)">{{ p.description || '—' }}</div>
                    </td>
                    <td>{{ p.managerName || 'Unassigned' }}</td>
                    <td>{{ p.memberCount }}</td>
                    <td>{{ p.taskCounts.total }}</td>
                    <td>
                      <div style="display:flex;gap:6px;flex-wrap:wrap">
                        <button type="button" class="btn btn-primary btn-sm" [disabled]="acting()" (click)="approve(p)">Approve</button>
                        <button type="button" class="btn btn-danger btn-sm" [disabled]="acting()" (click)="openReject(p)">Reject</button>
                        <a [routerLink]="['/projects', p.id]" class="btn btn-secondary btn-sm">Review</a>
                      </div>
                    </td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        </div>
      }

      <div class="card">
        <h3 style="margin-bottom: 14px">Project Progress Overview</h3>
        @if (d.projects.length === 0) {
          <div class="empty-state">
            <h4>No projects created yet</h4>
            <p>Create a project or wait for a Project Manager to submit one.</p>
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
                  <th>Members</th>
                  <th>Tasks (T/D/Done)</th>
                  <th style="min-width: 140px">Progress</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                @for (p of d.projects; track p.id) {
                  <tr>
                    <td><strong>{{ p.name }}</strong></td>
                    <td>{{ p.managerName || 'Unassigned' }}</td>
                    <td>
                      <span
                        class="badge"
                        [class.badge-success]="p.approvalStatus === 'APPROVED'"
                        [class.badge-warning]="p.approvalStatus === 'PENDING_APPROVAL'"
                        [class.badge-danger]="p.approvalStatus === 'REJECTED'"
                      >
                        {{ p.approvalStatus.replace('_', ' ') }}
                      </span>
                    </td>
                    <td><span class="badge badge-info">{{ p.status }}</span></td>
                    <td>{{ p.memberCount }}</td>
                    <td>{{ p.taskCounts.todo }} / {{ p.taskCounts.doing }} / {{ p.taskCounts.done }}</td>
                    <td>
                      <div style="display:flex;align-items:center;gap:8px">
                        <div class="progress-track"><div class="progress-fill" [style.width.%]="p.progressPercent"></div></div>
                        <span style="font-size:12px;font-weight:600">{{ p.progressPercent }}%</span>
                      </div>
                    </td>
                    <td><a [routerLink]="['/projects', p.id]" class="btn btn-secondary btn-sm">Open</a></td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        }
      </div>
    }

    @if (rejectTarget(); as target) {
      <div class="modal-backdrop" (click)="rejectTarget.set(null)">
        <div class="modal-panel" style="max-width:440px" (click)="$event.stopPropagation()">
          <div class="modal-header">
            <h3>Reject Project — {{ target.name }}</h3>
          </div>
          <div class="form-field">
            <label>Reason (optional, visible to the Project Manager)</label>
            <textarea class="textarea" [(ngModel)]="rejectReason" placeholder="Explain what needs to be updated..."></textarea>
          </div>
          <div class="modal-footer">
            <button type="button" class="btn btn-secondary" (click)="rejectTarget.set(null)">Cancel</button>
            <button type="button" class="btn btn-danger" [disabled]="acting()" (click)="confirmReject()">Reject Project</button>
          </div>
        </div>
      </div>
    }
  `,
  styles: [`
    .pending-accent { border-top: 3px solid var(--warning); }
  `],
})
export class AdminDashboardComponent implements OnInit {
  private readonly api = inject(DashboardApiService);
  private readonly projectApi = inject(ProjectApiService);
  private readonly toast = inject(ToastService);

  readonly loading = signal(true);
  readonly acting = signal(false);
  readonly error = signal<string | null>(null);
  readonly data = signal<AdminDashboardDto | null>(null);
  readonly rejectTarget = signal<ProjectDto | null>(null);
  rejectReason = '';

  ngOnInit(): void {
    this.reload();
  }

  reload(): void {
    this.loading.set(true);
    this.api.admin().subscribe({
      next: (res) => {
        this.data.set(res);
        this.loading.set(false);
      },
      error: (err) => {
        this.error.set(extractApiErrorMessage(err));
        this.loading.set(false);
      },
    });
  }

  approve(p: ProjectDto): void {
    this.acting.set(true);
    this.projectApi.approve(p.id).subscribe({
      next: () => {
        this.acting.set(false);
        this.toast.success('Project approved', `${p.name} is now visible to its assigned members.`);
        this.reload();
      },
      error: (err) => {
        this.acting.set(false);
        this.toast.error('Approval failed', extractApiErrorMessage(err));
      },
    });
  }

  openReject(p: ProjectDto): void {
    this.rejectReason = '';
    this.rejectTarget.set(p);
  }

  confirmReject(): void {
    const target = this.rejectTarget();
    if (!target) return;
    this.acting.set(true);
    this.projectApi.reject(target.id, this.rejectReason).subscribe({
      next: () => {
        this.acting.set(false);
        this.rejectTarget.set(null);
        this.toast.info('Project rejected', `${target.name} remains hidden from members.`);
        this.reload();
      },
      error: (err) => {
        this.acting.set(false);
        this.toast.error('Rejection failed', extractApiErrorMessage(err));
      },
    });
  }
}
