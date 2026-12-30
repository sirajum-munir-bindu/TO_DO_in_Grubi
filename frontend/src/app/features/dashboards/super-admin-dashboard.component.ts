import { DatePipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { catchError, of } from 'rxjs';
import { extractApiErrorMessage } from '../../core/auth.interceptor';
import { SuperAdminDashboardDto } from '../../models/api.models';
import { DashboardApiService } from '../../services/api.services';

interface HealthReadyResponse {
  status: string;
  checks?: {
    postgresql?: string;
    valkey?: string;
  };
}

@Component({
  selector: 'app-super-admin-dashboard',
  standalone: true,
  imports: [RouterLink, DatePipe],
  template: `
    <div class="sa-panel">
      <!-- Hero Header -->
      <section class="hero">
        <div class="hero-copy">
          <div class="hero-eyebrow">
            <span class="pulse-dot" [class.dot-down]="healthStatus() === 'DOWN'"></span>
            <span>{{ healthStatus() === 'UP' ? 'All core systems operational' : healthStatus() === 'CHECKING' ? 'Checking system health...' : 'Attention required' }}</span>
          </div>
          <h1>Super Admin Control Panel</h1>
          <p>Centralized command center for users, RBAC security, project governance, and real-time audit telemetry.</p>
        </div>
        <div class="hero-actions">
          <button type="button" class="hero-btn-ghost" (click)="refresh()" [disabled]="loading()">
            {{ loading() ? 'Refreshing...' : '↻ Refresh' }}
          </button>
          <a routerLink="/users" class="hero-btn-ghost">Users</a>
          <a routerLink="/roles" class="hero-btn-ghost">Roles</a>
          <a routerLink="/system" class="hero-btn-primary">Audit &amp; Settings</a>
        </div>
      </section>

      @if (loading() && !data()) {
        <div class="skeleton-grid">
          <div class="skeleton-card"></div>
          <div class="skeleton-card"></div>
          <div class="skeleton-card"></div>
          <div class="skeleton-card"></div>
        </div>
      } @else if (error()) {
        <div class="card error-box">
          <strong>Unable to load dashboard metrics.</strong>
          <p>{{ error() }}</p>
          <button type="button" class="btn btn-secondary btn-sm" (click)="refresh()">Try again</button>
        </div>
      } @else if (data(); as d) {
        <!-- Primary KPI Cards -->
        <section class="kpi-grid">
          <article class="kpi-card kpi-indigo">
            <div class="kpi-head">
              <span class="kpi-label">Active Users</span>
              <span class="kpi-icon icon-indigo">◉</span>
            </div>
            <div class="kpi-value">{{ d.totalUsers }}</div>
            <div class="kpi-foot">
              <span class="pill">{{ d.totalAdmins }} Admin</span>
              <span class="pill">{{ d.totalProjectManagers }} PM</span>
              <span class="pill">{{ d.totalEmployees }} Emp</span>
            </div>
          </article>

          <article class="kpi-card kpi-blue">
            <div class="kpi-head">
              <span class="kpi-label">Project Portfolio</span>
              <span class="kpi-icon icon-blue">▣</span>
            </div>
            <div class="kpi-value">{{ d.totalProjects }}</div>
            <div class="kpi-foot">
              <span class="pill pill-blue">{{ d.activeProjects }} active</span>
              <span class="pill">{{ d.planningProjects }} planning</span>
              <span class="pill pill-green">{{ d.completedProjects }} done</span>
            </div>
          </article>

          <article class="kpi-card" [class.kpi-amber]="(d.pendingApprovalsCount ?? 0) > 0" [class.kpi-green]="(d.pendingApprovalsCount ?? 0) === 0">
            <div class="kpi-head">
              <span class="kpi-label">Pending Approvals</span>
              <span class="kpi-icon" [class.icon-amber]="(d.pendingApprovalsCount ?? 0) > 0" [class.icon-green]="(d.pendingApprovalsCount ?? 0) === 0">◷</span>
            </div>
            <div class="kpi-value">{{ d.pendingApprovalsCount ?? 0 }}</div>
            <div class="kpi-foot">
              @if ((d.pendingApprovalsCount ?? 0) > 0) {
                <a routerLink="/dashboard/admin" class="kpi-link">Review approval queue →</a>
              } @else {
                <span class="kpi-muted">All submitted projects reviewed</span>
              }
            </div>
          </article>

          <article class="kpi-card kpi-green">
            <div class="kpi-head">
              <span class="kpi-label">Task Completion</span>
              <span class="kpi-icon icon-green">✓</span>
            </div>
            <div class="kpi-value">{{ taskCompletionPct() }}<span class="kpi-unit">%</span></div>
            <div class="kpi-foot">
              <span class="pill pill-brand">{{ d.taskCounts.doing }} doing</span>
              <span class="pill">{{ totalTasks() }} total tasks</span>
            </div>
          </article>
        </section>

        <!-- Visual Breakdown Row -->
        <section class="analytics-grid">
          <div class="panel-card">
            <div class="panel-head">
              <div>
                <h3>Organization Composition</h3>
                <p>Distribution of active accounts by primary role</p>
              </div>
              <a routerLink="/users" class="btn btn-ghost btn-sm">Directory →</a>
            </div>

            <div class="seg-bar" role="img" aria-label="Role distribution">
              <div class="seg seg-indigo" [style.width.%]="pct(d.totalAdmins, roleTotal())" [title]="'Admins: ' + d.totalAdmins"></div>
              <div class="seg seg-blue" [style.width.%]="pct(d.totalProjectManagers, roleTotal())" [title]="'Project Managers: ' + d.totalProjectManagers"></div>
              <div class="seg seg-emerald" [style.width.%]="pct(d.totalEmployees, roleTotal())" [title]="'Employees: ' + d.totalEmployees"></div>
            </div>

            <div class="dist-list">
              <div class="dist-row">
                <div class="dist-label"><span class="swatch sw-indigo"></span>Admins</div>
                <div class="dist-meta"><strong>{{ d.totalAdmins }}</strong><span>{{ pct(d.totalAdmins, roleTotal()) }}%</span></div>
              </div>
              <div class="dist-row">
                <div class="dist-label"><span class="swatch sw-blue"></span>Project Managers</div>
                <div class="dist-meta"><strong>{{ d.totalProjectManagers }}</strong><span>{{ pct(d.totalProjectManagers, roleTotal()) }}%</span></div>
              </div>
              <div class="dist-row">
                <div class="dist-label"><span class="swatch sw-emerald"></span>Employees</div>
                <div class="dist-meta"><strong>{{ d.totalEmployees }}</strong><span>{{ pct(d.totalEmployees, roleTotal()) }}%</span></div>
              </div>
            </div>
          </div>

          <div class="panel-card">
            <div class="panel-head">
              <div>
                <h3>Task Execution Pipeline</h3>
                <p>Live task status across all organizational projects</p>
              </div>
              <a routerLink="/projects" class="btn btn-ghost btn-sm">Projects →</a>
            </div>

            <div class="seg-bar" role="img" aria-label="Task status distribution">
              <div class="seg seg-slate" [style.width.%]="pct(d.taskCounts.todo, totalTasks())" [title]="'TO DO: ' + d.taskCounts.todo"></div>
              <div class="seg seg-indigo" [style.width.%]="pct(d.taskCounts.doing, totalTasks())" [title]="'DOING: ' + d.taskCounts.doing"></div>
              <div class="seg seg-emerald" [style.width.%]="pct(d.taskCounts.done, totalTasks())" [title]="'DONE: ' + d.taskCounts.done"></div>
            </div>

            <div class="task-tiles">
              <div class="task-tile">
                <span class="tile-dot sw-slate"></span>
                <span class="tile-name">TO DO</span>
                <strong class="tile-num">{{ d.taskCounts.todo }}</strong>
                <span class="tile-pct">{{ pct(d.taskCounts.todo, totalTasks()) }}%</span>
              </div>
              <div class="task-tile tile-doing">
                <span class="tile-dot sw-indigo"></span>
                <span class="tile-name">DOING</span>
                <strong class="tile-num">{{ d.taskCounts.doing }}</strong>
                <span class="tile-pct">{{ pct(d.taskCounts.doing, totalTasks()) }}%</span>
              </div>
              <div class="task-tile">
                <span class="tile-dot sw-emerald"></span>
                <span class="tile-name">DONE</span>
                <strong class="tile-num">{{ d.taskCounts.done }}</strong>
                <span class="tile-pct">{{ pct(d.taskCounts.done, totalTasks()) }}%</span>
              </div>
            </div>
          </div>
        </section>

        <!-- Quick Control Center & Live Infrastructure Status -->
        <section class="lower-grid">
          <div class="panel-card">
            <div class="panel-head" style="margin-bottom: 14px">
              <div>
                <h3>Quick Controls</h3>
                <p>Jump straight to high-privilege administrative areas</p>
              </div>
            </div>
            <div class="quick-grid">
              <a routerLink="/users" class="quick-tile">
                <span class="qt-icon icon-indigo">◉</span>
                <div>
                  <strong>User Directory</strong>
                  <p>Create Admins, PMs &amp; Employees</p>
                </div>
              </a>
              <a routerLink="/dashboard/admin" class="quick-tile">
                <span class="qt-icon icon-amber">◷</span>
                <div>
                  <strong>Project Approvals</strong>
                  <p>Approve or reject manager submissions</p>
                </div>
              </a>
              <a routerLink="/roles" class="quick-tile">
                <span class="qt-icon icon-blue">⛨</span>
                <div>
                  <strong>Roles &amp; Access</strong>
                  <p>Inspect 24 RBAC permissions</p>
                </div>
              </a>
              <a routerLink="/system" class="quick-tile">
                <span class="qt-icon icon-green">≡</span>
                <div>
                  <strong>Audit &amp; Settings</strong>
                  <p>System config &amp; security trail</p>
                </div>
              </a>
            </div>
          </div>

          <div class="panel-card">
            <div class="panel-head" style="margin-bottom: 14px">
              <div>
                <h3>Service Health</h3>
                <p>Live readiness probe from <code>/health/ready</code></p>
              </div>
            </div>
            <div class="health-list">
              <div class="health-item">
                <div class="health-name">
                  <span class="h-dot" [class.h-up]="healthStatus() === 'UP'" [class.h-down]="healthStatus() === 'DOWN'"></span>
                  <span>Play Framework API</span>
                </div>
                <span class="badge" [class.badge-success]="healthStatus() === 'UP'" [class.badge-danger]="healthStatus() === 'DOWN'" [class.badge-neutral]="healthStatus() === 'CHECKING'">
                  {{ healthStatus() }}
                </span>
              </div>
              <div class="health-item">
                <div class="health-name">
                  <span class="h-dot" [class.h-up]="pgStatus() === 'UP'" [class.h-down]="pgStatus() === 'DOWN'"></span>
                  <span>PostgreSQL Database</span>
                </div>
                <span class="badge" [class.badge-success]="pgStatus() === 'UP'" [class.badge-danger]="pgStatus() === 'DOWN'" [class.badge-neutral]="pgStatus() === 'CHECKING'">
                  {{ pgStatus() }}
                </span>
              </div>
              <div class="health-item">
                <div class="health-name">
                  <span class="h-dot" [class.h-up]="valkeyStatus() === 'UP'" [class.h-warn]="valkeyStatus() === 'DEGRADED'" [class.h-down]="valkeyStatus() === 'DOWN'"></span>
                  <span>Valkey Cache</span>
                </div>
                <span class="badge" [class.badge-success]="valkeyStatus() === 'UP'" [class.badge-warning]="valkeyStatus() === 'DEGRADED'" [class.badge-danger]="valkeyStatus() === 'DOWN'" [class.badge-neutral]="valkeyStatus() === 'CHECKING'">
                  {{ valkeyStatus() }}
                </span>
              </div>
            </div>
          </div>
        </section>

        <!-- Recent Audit Activity -->
        <section class="panel-card">
          <div class="panel-head" style="margin-bottom: 14px">
            <div>
              <h3>Recent Security &amp; System Activity</h3>
              <p>Latest audited authentication, RBAC, project, and task events</p>
            </div>
            <a routerLink="/system" class="btn btn-secondary btn-sm">View all logs →</a>
          </div>

          @if (d.recentActivity.length === 0) {
            <div class="empty-state">
              <h4>No activity recorded yet</h4>
              <p>Administrative actions and authentication events will appear here.</p>
            </div>
          } @else {
            <div class="table-wrap">
              <table class="data-table">
                <thead>
                  <tr>
                    <th>Event</th>
                    <th>Actor</th>
                    <th>Entity</th>
                    <th>IP Address</th>
                    <th>Timestamp</th>
                  </tr>
                </thead>
                <tbody>
                  @for (log of d.recentActivity; track log.id) {
                    <tr>
                      <td>
                        <span class="badge" [class]="actionBadgeClass(log.action)">
                          {{ formatAction(log.action) }}
                        </span>
                      </td>
                      <td>
                        <div class="actor-cell">
                          <span class="mini-avatar">{{ actorInitials(log.actorEmail) }}</span>
                          <span>{{ log.actorEmail || 'System' }}</span>
                        </div>
                      </td>
                      <td><code class="entity-tag">{{ log.entityType }}</code></td>
                      <td class="ip-cell">{{ log.ipAddress || '—' }}</td>
                      <td class="time-cell">{{ log.createdAt | date: 'medium' }}</td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          }
        </section>
      }
    </div>
  `,
  styles: [`
    .sa-panel {
      display: flex;
      flex-direction: column;
      gap: 20px;
    }

    /* Hero Banner */
    .hero {
      background: linear-gradient(135deg, #0f172a 0%, #1e293b 55%, #312e81 100%);
      color: #f8fafc;
      border-radius: 16px;
      padding: 26px 28px;
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      justify-content: space-between;
      gap: 18px;
      box-shadow: 0 12px 30px rgba(15, 23, 42, 0.16);
    }
    .hero-eyebrow {
      display: inline-flex;
      align-items: center;
      gap: 8px;
      font-size: 11.5px;
      font-weight: 600;
      letter-spacing: 0.03em;
      text-transform: uppercase;
      color: #cbd5e1;
      background: rgba(255, 255, 255, 0.08);
      border: 1px solid rgba(255, 255, 255, 0.12);
      padding: 4px 10px;
      border-radius: 999px;
      margin-bottom: 10px;
    }
    .pulse-dot {
      width: 8px;
      height: 8px;
      border-radius: 50%;
      background: #10b981;
      box-shadow: 0 0 0 4px rgba(16, 185, 129, 0.25);
    }
    .pulse-dot.dot-down {
      background: #ef4444;
      box-shadow: 0 0 0 4px rgba(239, 68, 68, 0.25);
    }
    .hero h1 {
      font-size: 24px;
      font-weight: 700;
      letter-spacing: -0.025em;
      margin: 0;
    }
    .hero p {
      color: #cbd5e1;
      font-size: 13.5px;
      margin-top: 5px;
      max-width: 560px;
    }
    .hero-actions {
      display: flex;
      flex-wrap: wrap;
      gap: 8px;
    }
    .hero-btn-ghost, .hero-btn-primary {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      padding: 8px 14px;
      border-radius: 8px;
      font-size: 13px;
      font-weight: 600;
      cursor: pointer;
      text-decoration: none;
      font-family: inherit;
      transition: background 0.15s ease, transform 0.15s ease;
    }
    .hero-btn-ghost {
      background: rgba(255, 255, 255, 0.08);
      color: #f8fafc;
      border: 1px solid rgba(255, 255, 255, 0.16);
    }
    .hero-btn-ghost:hover:not(:disabled) { background: rgba(255, 255, 255, 0.16); text-decoration: none; }
    .hero-btn-primary {
      background: #6366f1;
      color: #fff;
      border: 1px solid rgba(255, 255, 255, 0.2);
    }
    .hero-btn-primary:hover { background: #4f46e5; text-decoration: none; }

    /* KPI Grid */
    .kpi-grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(225px, 1fr));
      gap: 16px;
    }
    .kpi-card {
      background: var(--bg-surface);
      border: 1px solid var(--border-color);
      border-top: 3px solid transparent;
      border-radius: var(--radius-lg);
      padding: 18px 20px;
      box-shadow: var(--shadow-sm);
      transition: transform 0.15s ease, box-shadow 0.15s ease;
    }
    .kpi-card:hover {
      transform: translateY(-2px);
      box-shadow: var(--shadow-md);
    }
    .kpi-indigo { border-top-color: #4f46e5; }
    .kpi-blue { border-top-color: #2563eb; }
    .kpi-amber { border-top-color: #d97706; }
    .kpi-green { border-top-color: #059669; }
    .kpi-head {
      display: flex;
      align-items: center;
      justify-content: space-between;
    }
    .kpi-label {
      font-size: 12px;
      font-weight: 700;
      text-transform: uppercase;
      letter-spacing: 0.04em;
      color: var(--text-muted);
    }
    .kpi-icon {
      width: 32px;
      height: 32px;
      border-radius: 9px;
      display: grid;
      place-items: center;
      font-size: 14px;
      font-weight: 700;
    }
    .icon-indigo { background: #eef2ff; color: #4338ca; }
    .icon-blue { background: #eff6ff; color: #1d4ed8; }
    .icon-amber { background: #fffbeb; color: #b45309; }
    .icon-green { background: #ecfdf5; color: #047857; }
    .kpi-value {
      font-size: 32px;
      font-weight: 700;
      letter-spacing: -0.03em;
      color: var(--text-primary);
      margin: 10px 0 8px;
      line-height: 1;
    }
    .kpi-unit { font-size: 18px; color: var(--text-muted); margin-left: 2px; font-weight: 600; }
    .kpi-foot {
      display: flex;
      flex-wrap: wrap;
      gap: 6px;
      align-items: center;
    }
    .pill {
      font-size: 11px;
      font-weight: 600;
      background: #f1f5f9;
      color: #475569;
      padding: 2px 8px;
      border-radius: 999px;
    }
    .pill-blue { background: #eff6ff; color: #1d4ed8; }
    .pill-green { background: #ecfdf5; color: #047857; }
    .pill-brand { background: #eef2ff; color: #3730a3; }
    .kpi-link { font-size: 12px; font-weight: 600; color: #b45309; }
    .kpi-muted { font-size: 12px; color: var(--text-muted); }

    /* Shared Panel Cards */
    .analytics-grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(340px, 1fr));
      gap: 18px;
    }
    .lower-grid {
      display: grid;
      grid-template-columns: minmax(320px, 1.55fr) minmax(260px, 1fr);
      gap: 18px;
    }
    .panel-card {
      background: var(--bg-surface);
      border: 1px solid var(--border-color);
      border-radius: var(--radius-lg);
      box-shadow: var(--shadow-sm);
      padding: 20px 22px;
    }
    .panel-head {
      display: flex;
      align-items: flex-start;
      justify-content: space-between;
      gap: 12px;
      margin-bottom: 16px;
    }
    .panel-head h3 { font-size: 15.5px; font-weight: 700; color: var(--text-primary); }
    .panel-head p { font-size: 12.5px; color: var(--text-muted); margin-top: 2px; }

    /* Segmented Bars */
    .seg-bar {
      width: 100%;
      height: 11px;
      border-radius: 999px;
      background: #e2e8f0;
      overflow: hidden;
      display: flex;
      gap: 2px;
      margin-bottom: 16px;
    }
    .seg { height: 100%; transition: width 0.3s ease; min-width: 0; }
    .seg-indigo, .sw-indigo { background: #4f46e5; }
    .seg-blue, .sw-blue { background: #2563eb; }
    .seg-emerald, .sw-emerald { background: #10b981; }
    .seg-slate, .sw-slate { background: #64748b; }

    .dist-list { display: flex; flex-direction: column; gap: 10px; }
    .dist-row {
      display: flex;
      align-items: center;
      justify-content: space-between;
      padding: 8px 12px;
      border-radius: 8px;
      background: var(--bg-subtle);
      border: 1px solid var(--border-color);
    }
    .dist-label { display: flex; align-items: center; gap: 9px; font-size: 13px; font-weight: 500; color: var(--text-primary); }
    .swatch { width: 10px; height: 10px; border-radius: 3px; }
    .dist-meta { display: flex; align-items: center; gap: 10px; font-size: 13px; }
    .dist-meta span { color: var(--text-muted); font-size: 12px; min-width: 34px; text-align: right; }

    .task-tiles {
      display: grid;
      grid-template-columns: repeat(3, 1fr);
      gap: 10px;
    }
    .task-tile {
      border: 1px solid var(--border-color);
      background: var(--bg-subtle);
      border-radius: 10px;
      padding: 12px;
      display: flex;
      flex-direction: column;
      gap: 4px;
    }
    .tile-doing { background: #eef2ff; border-color: #c7d2fe; }
    .tile-dot { width: 8px; height: 8px; border-radius: 50%; margin-bottom: 2px; }
    .tile-name { font-size: 11px; font-weight: 700; letter-spacing: 0.04em; color: var(--text-muted); }
    .tile-num { font-size: 24px; font-weight: 700; color: var(--text-primary); line-height: 1.1; }
    .tile-pct { font-size: 11.5px; color: var(--text-secondary); }

    /* Quick Controls */
    .quick-grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(210px, 1fr));
      gap: 12px;
    }
    .quick-tile {
      display: flex;
      align-items: center;
      gap: 12px;
      padding: 14px;
      border: 1px solid var(--border-color);
      border-radius: 11px;
      background: var(--bg-subtle);
      color: var(--text-primary);
      text-decoration: none;
      transition: border-color 0.15s ease, background 0.15s ease, transform 0.15s ease;
    }
    .quick-tile:hover {
      border-color: var(--brand);
      background: #fff;
      transform: translateY(-1px);
      text-decoration: none;
    }
    .qt-icon {
      width: 36px;
      height: 36px;
      border-radius: 9px;
      display: grid;
      place-items: center;
      font-size: 15px;
      flex-shrink: 0;
    }
    .quick-tile strong { display: block; font-size: 13.5px; }
    .quick-tile p { font-size: 12px; color: var(--text-muted); margin-top: 1px; }

    /* Health List */
    .health-list { display: flex; flex-direction: column; gap: 10px; }
    .health-item {
      display: flex;
      align-items: center;
      justify-content: space-between;
      padding: 11px 13px;
      border: 1px solid var(--border-color);
      border-radius: 9px;
      background: var(--bg-subtle);
    }
    .health-name { display: flex; align-items: center; gap: 9px; font-size: 13px; font-weight: 500; }
    .h-dot { width: 9px; height: 9px; border-radius: 50%; background: #94a3b8; }
    .h-dot.h-up { background: #10b981; }
    .h-dot.h-warn { background: #f59e0b; }
    .h-dot.h-down { background: #ef4444; }

    /* Activity Table */
    .actor-cell { display: flex; align-items: center; gap: 8px; }
    .mini-avatar {
      width: 24px;
      height: 24px;
      border-radius: 50%;
      background: #e2e8f0;
      color: #334155;
      font-size: 10px;
      font-weight: 700;
      display: grid;
      place-items: center;
      flex-shrink: 0;
    }
    .entity-tag {
      font-size: 11.5px;
      background: #f1f5f9;
      color: #334155;
      padding: 2px 6px;
      border-radius: 5px;
    }
    .ip-cell, .time-cell { font-size: 12.5px; color: var(--text-muted); white-space: nowrap; }

    /* Loading Skeletons & Errors */
    .skeleton-grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(225px, 1fr));
      gap: 16px;
    }
    .skeleton-card {
      height: 124px;
      border-radius: var(--radius-lg);
      background: linear-gradient(90deg, #e2e8f0 25%, #f1f5f9 50%, #e2e8f0 75%);
      background-size: 200% 100%;
      animation: shimmer 1.2s infinite;
    }
    @keyframes shimmer {
      from { background-position: 200% 0; }
      to { background-position: -200% 0; }
    }
    .error-box {
      border-left: 4px solid var(--danger);
      display: flex;
      flex-direction: column;
      gap: 8px;
      align-items: flex-start;
    }

    @media (max-width: 960px) {
      .lower-grid { grid-template-columns: 1fr; }
    }
  `],
})
export class SuperAdminDashboardComponent implements OnInit {
  private readonly api = inject(DashboardApiService);
  private readonly http = inject(HttpClient);

  readonly loading = signal(true);
  readonly error = signal<string | null>(null);
  readonly data = signal<SuperAdminDashboardDto | null>(null);

  readonly healthStatus = signal<'CHECKING' | 'UP' | 'DOWN'>('CHECKING');
  readonly pgStatus = signal<'CHECKING' | 'UP' | 'DOWN'>('CHECKING');
  readonly valkeyStatus = signal<'CHECKING' | 'UP' | 'DEGRADED' | 'DOWN'>('CHECKING');

  readonly roleTotal = computed(() => {
    const d = this.data();
    if (!d) return 0;
    return d.totalAdmins + d.totalProjectManagers + d.totalEmployees;
  });

  readonly totalTasks = computed(() => {
    const d = this.data();
    if (!d) return 0;
    return d.taskCounts.todo + d.taskCounts.doing + d.taskCounts.done;
  });

  readonly taskCompletionPct = computed(() => {
    const d = this.data();
    const total = this.totalTasks();
    if (!d || total === 0) return 0;
    return Math.round((d.taskCounts.done / total) * 100);
  });

  ngOnInit(): void {
    this.refresh();
  }

  refresh(): void {
    this.loading.set(true);
    this.error.set(null);

    this.api.superAdmin().subscribe({
      next: (res) => {
        this.data.set(res);
        this.loading.set(false);
      },
      error: (err) => {
        this.error.set(extractApiErrorMessage(err));
        this.loading.set(false);
      },
    });

    this.http
      .get<HealthReadyResponse>('/health/ready')
      .pipe(catchError(() => of<HealthReadyResponse>({ status: 'DOWN', checks: { postgresql: 'DOWN', valkey: 'DOWN' } })))
      .subscribe((h) => {
        this.healthStatus.set(h.status === 'UP' ? 'UP' : 'DOWN');
        this.pgStatus.set(h.checks?.postgresql === 'UP' ? 'UP' : 'DOWN');
        const vk = h.checks?.valkey;
        this.valkeyStatus.set(vk === 'UP' ? 'UP' : vk === 'DEGRADED' ? 'DEGRADED' : 'DOWN');
      });
  }

  pct(value: number, total: number): number {
    if (total <= 0) return 0;
    return Math.round((value / total) * 100);
  }

  formatAction(action: string): string {
    return action.replace(/_/g, ' ');
  }

  actionBadgeClass(action: string): string {
    if (action.includes('FAIL') || action.includes('REJECT') || action.includes('DEACTIVAT') || action.includes('REUSE')) {
      return 'badge-danger';
    }
    if (action.includes('APPROV') || action.includes('SUCCESS') || action.includes('CREATED')) {
      return 'badge-success';
    }
    if (action.includes('UPDATED') || action.includes('CHANGED') || action.includes('ASSIGNED')) {
      return 'badge-warning';
    }
    return 'badge-info';
  }

  actorInitials(email?: string | null): string {
    if (!email) return 'SY';
    return email.slice(0, 2).toUpperCase();
  }
}
