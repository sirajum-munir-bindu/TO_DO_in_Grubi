import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { extractApiErrorMessage } from '../../core/auth.interceptor';
import { ToastService } from '../../core/toast.service';
import { AuditLogDto, PaginationMeta, SystemSettingDto } from '../../models/api.models';
import { SystemApiService } from '../../services/api.services';

@Component({
  selector: 'app-system',
  standalone: true,
  imports: [DatePipe, FormsModule],
  template: `
    <div class="page-header">
      <div>
        <h1 class="page-title">Audit Logs &amp; System Settings</h1>
        <p class="page-subtitle">Security trail and organization-wide configuration</p>
      </div>
    </div>

    <div class="card" style="margin-bottom:20px">
      <h3 style="margin-bottom:12px">System Settings</h3>
      <div class="table-wrap">
        <table class="data-table">
          <thead>
            <tr>
              <th>Key</th>
              <th>Description</th>
              <th style="min-width:220px">Value</th>
              <th>Action</th>
            </tr>
          </thead>
          <tbody>
            @for (s of settings(); track s.key) {
              <tr>
                <td><code>{{ s.key }}</code></td>
                <td>{{ s.description }}</td>
                <td><input class="input" [(ngModel)]="settingValues[s.key]" /></td>
                <td><button type="button" class="btn btn-primary btn-sm" (click)="saveSetting(s.key)">Save</button></td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    </div>

    <div class="card">
      <div class="page-header" style="margin-bottom:12px">
        <h3>Audit Logs</h3>
        <div style="display:flex;gap:8px">
          <input class="input" style="min-width:200px" placeholder="Filter by action..." [(ngModel)]="actionFilter" (keyup.enter)="loadLogs(1)" />
          <button type="button" class="btn btn-secondary btn-sm" (click)="loadLogs(1)">Search</button>
        </div>
      </div>
      @if (logs().length === 0) {
        <div class="empty-state"><h4>No matching audit entries</h4></div>
      } @else {
        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>Time</th>
                <th>Action</th>
                <th>Actor</th>
                <th>Entity</th>
                <th>IP</th>
              </tr>
            </thead>
            <tbody>
              @for (l of logs(); track l.id) {
                <tr>
                  <td>{{ l.createdAt | date: 'short' }}</td>
                  <td><span class="badge badge-info">{{ l.action }}</span></td>
                  <td>{{ l.actorEmail || 'System' }}</td>
                  <td>{{ l.entityType }}</td>
                  <td>{{ l.ipAddress || '—' }}</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
        @if (meta(); as m) {
          <div class="pagination">
            <span>Page {{ m.page }} of {{ m.totalPages }} ({{ m.total }} events)</span>
            <div style="display:flex;gap:6px">
              <button type="button" class="btn btn-secondary btn-sm" [disabled]="m.page <= 1" (click)="loadLogs(m.page - 1)">Prev</button>
              <button type="button" class="btn btn-secondary btn-sm" [disabled]="m.page >= m.totalPages" (click)="loadLogs(m.page + 1)">Next</button>
            </div>
          </div>
        }
      }
    </div>
  `,
})
export class SystemComponent implements OnInit {
  private readonly api = inject(SystemApiService);
  private readonly toast = inject(ToastService);

  readonly settings = signal<SystemSettingDto[]>([]);
  readonly logs = signal<AuditLogDto[]>([]);
  readonly meta = signal<PaginationMeta | null>(null);
  settingValues: Record<string, string> = {};
  actionFilter = '';

  ngOnInit(): void {
    this.api.listSettings().subscribe({
      next: (list) => {
        this.settings.set(list);
        for (const s of list) this.settingValues[s.key] = s.value;
      },
      error: (err) => this.toast.error('Failed to load settings', extractApiErrorMessage(err)),
    });
    this.loadLogs(1);
  }

  loadLogs(page: number): void {
    this.api.auditLogs(page, 20, this.actionFilter).subscribe({
      next: (res) => {
        this.logs.set(res.data);
        this.meta.set(res.meta ?? null);
      },
      error: (err) => this.toast.error('Failed to load audit logs', extractApiErrorMessage(err)),
    });
  }

  saveSetting(key: string): void {
    const value = this.settingValues[key] ?? '';
    this.api.updateSetting(key, value).subscribe({
      next: () => this.toast.success('Setting saved', key),
      error: (err) => this.toast.error('Failed to save setting', extractApiErrorMessage(err)),
    });
  }
}
