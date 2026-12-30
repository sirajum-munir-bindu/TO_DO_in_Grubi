import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { extractApiErrorMessage } from '../../core/auth.interceptor';
import { EmployeeDashboardDto } from '../../models/api.models';
import { DashboardApiService } from '../../services/api.services';

@Component({
  selector: 'app-employee-dashboard',
  standalone: true,
  imports: [RouterLink, DatePipe],
  template: `
    <div class="page-header">
      <div>
        <h1 class="page-title">My Workspace</h1>
        <p class="page-subtitle">Your assigned projects, task counts, and upcoming deadlines</p>
      </div>
      <a routerLink="/projects" class="btn btn-primary">All My Projects</a>
    </div>

    @if (loading()) {
      <div class="card">Loading your workspace...</div>
    } @else if (error()) {
      <div class="card" style="color: var(--danger)">{{ error() }}</div>
    } @else if (data(); as d) {
      <div class="stats-grid employee-stats">
        <div class="stat-card">
          <span class="stat-label">My Projects</span>
          <span class="stat-value">{{ d.myProjectsCount }}</span>
          <span class="stat-hint">{{ d.assignedTasksCount }} total assigned tasks</span>
        </div>
        <div class="stat-card" [class.stat-card-pending]="pendingCount(d) > 0" [class.stat-card-clear]="pendingCount(d) === 0">
          <div style="display:flex;align-items:center;justify-content:space-between;gap:8px">
            <span class="stat-label">Pending Work</span>
            <span class="badge" [class.badge-warning]="pendingCount(d) > 0" [class.badge-success]="pendingCount(d) === 0">
              {{ pendingCount(d) > 0 ? 'Pending' : 'All Clear' }}
            </span>
          </div>
          <span class="stat-value">{{ pendingCount(d) }}</span>
          <span class="stat-hint">
            @if (pendingCount(d) > 0) {
              {{ d.todoCount }} to do · {{ d.doingCount }} in progress
            } @else {
              All assigned work completed
            }
          </span>
        </div>
        <div class="stat-card">
          <span class="stat-label">To Do</span>
          <span class="stat-value">{{ d.todoCount }}</span>
          <span class="stat-hint">Not started yet</span>
        </div>
        <div class="stat-card">
          <span class="stat-label">Doing</span>
          <span class="stat-value">{{ d.doingCount }}</span>
          <span class="stat-hint">Currently in progress</span>
        </div>
        <div class="stat-card">
          <span class="stat-label">Done</span>
          <span class="stat-value">{{ d.doneCount }}</span>
          <span class="stat-hint">Completed tasks</span>
        </div>
      </div>

      <div class="two-col">
        <div class="card">
          <h3 style="margin-bottom: 14px">Assigned Projects</h3>
          @if (d.projects.length === 0) {
            <div class="empty-state">
              <h4>No projects assigned yet</h4>
              <p>When a Project Manager adds you to a project, it will appear here.</p>
            </div>
          } @else {
            <div style="display:flex;flex-direction:column;gap:12px">
              @for (p of d.projects; track p.id) {
                <div class="proj-row">
                  <div style="min-width:0">
                    <strong>{{ p.name }}</strong>
                    <div style="font-size:12px;color:var(--text-muted)">
                      {{ p.taskCounts.doing > 0 ? '1 task active (DOING)' : 'Ready to start a task' }} · {{ p.progressPercent }}% done
                    </div>
                  </div>
                  <a [routerLink]="['/projects', p.id, 'kanban']" class="btn btn-primary btn-sm">Open Board</a>
                </div>
              }
            </div>
          }
        </div>

        <div class="card">
          <h3 style="margin-bottom: 14px">Upcoming Deadlines</h3>
          @if (d.upcomingDeadlines.length === 0) {
            <div class="empty-state">
              <h4>All caught up!</h4>
              <p>No upcoming open task deadlines.</p>
            </div>
          } @else {
            <div style="display:flex;flex-direction:column;gap:10px">
              @for (t of d.upcomingDeadlines; track t.id) {
                <div class="proj-row">
                  <div style="min-width:0">
                    <strong>{{ t.title }}</strong>
                    <div style="font-size:12px;color:var(--text-muted)">{{ t.projectName }} · Due {{ t.dueDate | date: 'mediumDate' }}</div>
                  </div>
                  <span class="badge" [class.badge-danger]="t.priority === 'URGENT'" [class.badge-warning]="t.priority === 'HIGH'" [class.badge-info]="t.priority === 'MEDIUM'" [class.badge-neutral]="t.priority === 'LOW'">
                    {{ t.priority }}
                  </span>
                </div>
              }
            </div>
          }
        </div>
      </div>

      @if (d.recentlyUpdated.length > 0) {
        <div class="card" style="margin-top: 20px">
          <h3 style="margin-bottom: 12px">Recently Updated Tasks</h3>
          <div class="table-wrap">
            <table class="data-table">
              <thead>
                <tr>
                  <th>Task</th>
                  <th>Project</th>
                  <th>Status</th>
                  <th>Priority</th>
                  <th>Updated</th>
                </tr>
              </thead>
              <tbody>
                @for (t of d.recentlyUpdated; track t.id) {
                  <tr>
                    <td><a [routerLink]="['/projects', t.projectId, 'kanban']"><strong>{{ t.title }}</strong></a></td>
                    <td>{{ t.projectName }}</td>
                    <td><span class="badge" [class.badge-success]="t.status === 'DONE'" [class.badge-brand]="t.status === 'DOING'" [class.badge-neutral]="t.status === 'TODO'">{{ t.status }}</span></td>
                    <td>{{ t.priority }}</td>
                    <td>{{ t.updatedAt | date: 'short' }}</td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        </div>
      }
    }
  `,
  styles: [`
    .employee-stats {
      grid-template-columns: repeat(auto-fit, minmax(175px, 1fr));
    }
    .stat-card-pending {
      border-top: 3px solid var(--warning);
    }
    .stat-card-clear {
      border-top: 3px solid var(--success);
    }
    .two-col {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(320px, 1fr));
      gap: 20px;
    }
    .proj-row {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 12px;
      padding: 12px;
      border: 1px solid var(--border-color);
      border-radius: var(--radius-md);
      background: var(--bg-subtle);
    }
  `],
})
export class EmployeeDashboardComponent implements OnInit {
  private readonly api = inject(DashboardApiService);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);
  readonly data = signal<EmployeeDashboardDto | null>(null);

  pendingCount(d: EmployeeDashboardDto): number {
    return d.pendingCount ?? d.todoCount + d.doingCount;
  }

  ngOnInit(): void {
    this.api.employee().subscribe({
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
}
