import { Component, Input } from '@angular/core';
import { ProjectMemberStatsResponse } from '../models/api.models';

@Component({
  selector: 'app-member-stats-table',
  standalone: true,
  template: `
    @if (loading) {
      <p style="color: var(--text-muted); font-size: 13px">Loading team member statistics...</p>
    } @else if (error) {
      <p style="color: var(--danger); font-size: 13px">{{ error }}</p>
    } @else if (stats; as s) {
      @if (s.members.length === 0) {
        <div class="empty-state">
          <h4>No team members in this project</h4>
          <p>Add employees to this project to track their task statistics.</p>
        </div>
      } @else {
        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>Team Member</th>
                <th>Role</th>
                <th>Total</th>
                <th>Pending</th>
                <th>To Do</th>
                <th>Doing</th>
                <th>Done</th>
                <th>Overdue</th>
                <th style="min-width: 150px">Completion</th>
              </tr>
            </thead>
            <tbody>
              @for (m of s.members; track m.userId) {
                <tr>
                  <td>
                    <strong>{{ m.fullName }}</strong>
                    <div style="font-size: 12px; color: var(--text-muted)">{{ m.email }}</div>
                  </td>
                  <td>
                    <span class="badge badge-neutral">{{ formatRole(m.roles[0] || 'EMPLOYEE') }}</span>
                  </td>
                  <td><strong>{{ m.totalTasks }}</strong></td>
                  <td>
                    <span class="badge" [class.badge-warning]="m.pendingCount > 0" [class.badge-success]="m.pendingCount === 0">
                      {{ m.pendingCount }}
                    </span>
                  </td>
                  <td>{{ m.todoCount }}</td>
                  <td>
                    <span class="badge" [class.badge-brand]="m.doingCount > 0" [class.badge-neutral]="m.doingCount === 0">
                      {{ m.doingCount }}
                    </span>
                  </td>
                  <td><span class="badge badge-success">{{ m.doneCount }}</span></td>
                  <td>
                    @if (m.overdueCount > 0) {
                      <span class="badge badge-danger">{{ m.overdueCount }} overdue</span>
                    } @else {
                      <span style="color: var(--text-muted)">0</span>
                    }
                  </td>
                  <td>
                    <div style="display: flex; align-items: center; gap: 8px">
                      <div class="progress-track">
                        <div class="progress-fill" [style.width.%]="m.completionPercent"></div>
                      </div>
                      <span style="font-size: 12px; font-weight: 600; min-width: 34px">{{ m.completionPercent }}%</span>
                    </div>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>

        @if (s.unassignedTasks > 0) {
          <p class="unassigned-note">
            Note: This project also has <strong>{{ s.unassignedTasks }}</strong> unassigned task{{ s.unassignedTasks === 1 ? '' : 's' }}.
          </p>
        }
      }
    }
  `,
  styles: [`
    .unassigned-note {
      margin-top: 12px;
      font-size: 12.5px;
      color: var(--text-secondary);
      background: var(--bg-subtle);
      border: 1px solid var(--border-color);
      border-radius: var(--radius-sm);
      padding: 8px 12px;
    }
  `],
})
export class MemberStatsTableComponent {
  @Input() stats: ProjectMemberStatsResponse | null = null;
  @Input() loading = false;
  @Input() error: string | null = null;

  formatRole(role: string): string {
    return role.replace(/_/g, ' ').replace(/\b\w/g, (c) => c.toUpperCase());
  }
}
