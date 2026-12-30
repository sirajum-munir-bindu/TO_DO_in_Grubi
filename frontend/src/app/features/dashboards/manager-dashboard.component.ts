import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { extractApiErrorMessage } from '../../core/auth.interceptor';
import { ManagerDashboardDto, ProjectMemberStatsResponse } from '../../models/api.models';
import { DashboardApiService, ProjectApiService } from '../../services/api.services';
import { MemberStatsTableComponent } from '../../shared/member-stats-table.component';

@Component({
  selector: 'app-manager-dashboard',
  standalone: true,
  imports: [RouterLink, FormsModule, MemberStatsTableComponent],
  template: `
    <div class="page-header">
      <div>
        <h1 class="page-title">Project Manager Dashboard</h1>
        <p class="page-subtitle">Track your assigned projects, team member statistics, and active task flow</p>
      </div>
      <a routerLink="/projects" class="btn btn-primary">Manage My Projects</a>
    </div>

    @if (loading()) {
      <div class="card">Loading manager metrics...</div>
    } @else if (error()) {
      <div class="card" style="color: var(--danger)">{{ error() }}</div>
    } @else if (data(); as d) {
      <div class="stats-grid">
        <div class="stat-card">
          <span class="stat-label">My Projects</span>
          <span class="stat-value">{{ d.myProjectsCount }}</span>
          <span class="stat-hint">{{ d.totalMembers }} total member seats</span>
        </div>
        <div class="stat-card">
          <span class="stat-label">Pending (To Do)</span>
          <span class="stat-value">{{ d.todoTasks }}</span>
          <span class="stat-hint">Out of {{ d.totalTasks }} total tasks</span>
        </div>
        <div class="stat-card">
          <span class="stat-label">Active (Doing)</span>
          <span class="stat-value">{{ d.doingTasks }}</span>
          <span class="stat-hint">Max 1 active task per project</span>
        </div>
        <div class="stat-card">
          <span class="stat-label">Completed (Done)</span>
          <span class="stat-value">{{ d.doneTasks }}</span>
          <span class="stat-hint">Across your projects</span>
        </div>
      </div>

      <div class="card" style="margin-bottom: 20px">
        <h3 style="margin-bottom: 14px">My Projects</h3>
        @if (d.projects.length === 0) {
          <div class="empty-state">
            <h4>No projects assigned yet</h4>
            <p>Create a new project from the Projects page to start organizing your team.</p>
          </div>
        } @else {
          <div class="project-cards">
            @for (p of d.projects; track p.id) {
              <div class="project-item" [class.project-selected]="selectedProjectId() === p.id">
                <div style="display:flex;justify-content:space-between;align-items:start;gap:8px;flex-wrap:wrap">
                  <h4>{{ p.name }}</h4>
                  <div style="display:flex;gap:5px;flex-wrap:wrap">
                    <span
                      class="badge"
                      [class.badge-success]="p.approvalStatus === 'APPROVED'"
                      [class.badge-warning]="p.approvalStatus === 'PENDING_APPROVAL'"
                      [class.badge-danger]="p.approvalStatus === 'REJECTED'"
                    >
                      {{ p.approvalStatus.replace('_', ' ') }}
                    </span>
                    <span class="badge badge-info">{{ p.status }}</span>
                  </div>
                </div>
                @if (p.approvalStatus === 'PENDING_APPROVAL') {
                  <p style="font-size:11.5px;color:#b45309;margin-top:4px">Waiting for Admin approval — hidden from members until approved.</p>
                } @else if (p.approvalStatus === 'REJECTED' && p.rejectionReason) {
                  <p style="font-size:11.5px;color:var(--danger);margin-top:4px">Rejected: {{ p.rejectionReason }}</p>
                }
                <p style="font-size:12.5px;color:var(--text-secondary);margin:6px 0 12px">{{ p.description || 'No description' }}</p>
                <div class="progress-track"><div class="progress-fill" [style.width.%]="p.progressPercent"></div></div>
                <div style="display:flex;justify-content:space-between;align-items:center;margin-top:10px;font-size:12px;color:var(--text-muted);gap:8px;flex-wrap:wrap">
                  <span>{{ p.memberCount }} members · {{ p.taskCounts.done }}/{{ p.taskCounts.total }} done</span>
                  <div style="display:flex;gap:6px">
                    <button type="button" class="btn btn-secondary btn-sm" (click)="selectProjectStats(p.id)">Team Stats</button>
                    <a [routerLink]="['/projects', p.id]" class="btn btn-secondary btn-sm">Details</a>
                    <a [routerLink]="['/projects', p.id, 'kanban']" class="btn btn-primary btn-sm">Kanban</a>
                  </div>
                </div>
              </div>
            }
          </div>
        }
      </div>

      @if (d.projects.length > 0) {
        <div class="card">
          <div class="page-header" style="margin-bottom: 14px">
            <div>
              <h3>Team Member Statistics</h3>
              <p class="page-subtitle">Per-member task breakdown, pending work, overdue items, and completion rate</p>
            </div>
            <select class="select" style="min-width: 220px" [ngModel]="selectedProjectId()" (ngModelChange)="selectProjectStats($event)">
              @for (p of d.projects; track p.id) {
                <option [value]="p.id">{{ p.name }}</option>
              }
            </select>
          </div>

          <app-member-stats-table
            [stats]="memberStats()"
            [loading]="statsLoading()"
            [error]="statsError()"
          />
        </div>
      }
    }
  `,
  styles: [`
    .project-cards {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
      gap: 14px;
    }
    .project-item {
      border: 1px solid var(--border-color);
      border-radius: var(--radius-md);
      padding: 16px;
      background: var(--bg-subtle);
      transition: border-color 0.15s ease, box-shadow 0.15s ease;
    }
    .project-selected {
      border-color: var(--brand);
      box-shadow: 0 0 0 2px rgba(79, 70, 229, 0.12);
    }
  `],
})
export class ManagerDashboardComponent implements OnInit {
  private readonly api = inject(DashboardApiService);
  private readonly projectApi = inject(ProjectApiService);

  readonly loading = signal(true);
  readonly error = signal<string | null>(null);
  readonly data = signal<ManagerDashboardDto | null>(null);

  readonly selectedProjectId = signal<string>('');
  readonly memberStats = signal<ProjectMemberStatsResponse | null>(null);
  readonly statsLoading = signal(false);
  readonly statsError = signal<string | null>(null);

  ngOnInit(): void {
    this.api.manager().subscribe({
      next: (res) => {
        this.data.set(res);
        this.loading.set(false);
        if (res.projects.length > 0) {
          this.selectProjectStats(res.projects[0].id);
        }
      },
      error: (err) => {
        this.error.set(extractApiErrorMessage(err));
        this.loading.set(false);
      },
    });
  }

  selectProjectStats(projectId: string): void {
    if (!projectId) return;
    this.selectedProjectId.set(projectId);
    this.statsLoading.set(true);
    this.statsError.set(null);

    this.projectApi.getMemberStats(projectId).subscribe({
      next: (res) => {
        this.memberStats.set(res);
        this.statsLoading.set(false);
      },
      error: (err) => {
        this.statsError.set(extractApiErrorMessage(err, 'Failed to load team member statistics.'));
        this.memberStats.set(null);
        this.statsLoading.set(false);
      },
    });
  }
}
