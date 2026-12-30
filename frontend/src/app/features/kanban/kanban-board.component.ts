import { CdkDragDrop, DragDropModule } from '@angular/cdk/drag-drop';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { extractApiErrorMessage } from '../../core/auth.interceptor';
import { ToastService } from '../../core/toast.service';
import { ProjectDto, TaskDto, TaskHistoryDto, TaskStatus } from '../../models/api.models';
import { ProjectApiService, TaskApiService } from '../../services/api.services';

@Component({
  selector: 'app-kanban-board',
  standalone: true,
  imports: [DragDropModule, RouterLink, DatePipe],
  template: `
    <div class="page-header">
      <div>
        <a [routerLink]="['/projects', projectId]" style="font-size:12.5px">← Back to Project Details</a>
        <h1 class="page-title" style="margin-top:4px">{{ project()?.name || 'Kanban Board' }}</h1>
        <p class="page-subtitle">
          Strict WIP limit enforced: <strong>at most 1 task in DOING per project</strong> (validated by frontend, Play API lock &amp; PostgreSQL unique index)
        </p>
      </div>
      <div style="display:flex;gap:8px;align-items:center">
        @if (syncing()) {
          <span class="badge badge-info">Syncing...</span>
        }
        <button type="button" class="btn btn-secondary" (click)="refresh()" [disabled]="syncing()">Refresh Board</button>
      </div>
    </div>

    @if (activeDoingTask(); as doing) {
      <div class="wip-banner wip-active">
        <strong>Active task in progress:</strong> "{{ doing.title }}"
        <span>({{ doing.assigneeName || 'Unassigned' }})</span> —
        Complete or pause it before another task can enter <strong>DOING</strong>.
      </div>
    } @else if (!loading()) {
      <div class="wip-banner wip-open">
        <strong>DOING slot is open!</strong> Drag one eligible <strong>TO DO</strong> task into <strong>DOING</strong> to begin work.
      </div>
    }

    @if (loading()) {
      <div class="card">Loading Kanban board...</div>
    } @else {
      <div class="board" cdkDropListGroup>
        <!-- COLUMN 1: TO DO -->
        <section class="column">
          <header class="col-header">
            <div class="col-title">
              <span class="dot dot-todo"></span>
              <h3>TO DO</h3>
            </div>
            <span class="col-count">{{ todoTasks().length }}</span>
          </header>

          <div
            class="col-body"
            cdkDropList
            id="col-TODO"
            [cdkDropListData]="todoTasks()"
            (cdkDropListDropped)="onDrop($event, 'TODO')"
          >
            @for (t of todoTasks(); track t.id) {
              <article class="task-card" cdkDrag [cdkDragData]="t" [cdkDragDisabled]="!canDrag(t) || syncing()">
                <div class="task-top">
                  <span class="badge" [class.badge-danger]="t.priority === 'URGENT'" [class.badge-warning]="t.priority === 'HIGH'" [class.badge-info]="t.priority === 'MEDIUM'" [class.badge-neutral]="t.priority === 'LOW'">
                    {{ t.priority }}
                  </span>
                  <button type="button" class="history-btn" (click)="openHistory(t)">History</button>
                </div>
                <h4>{{ t.title }}</h4>
                @if (t.description) {
                  <p class="task-desc">{{ t.description }}</p>
                }
                <div class="task-meta">
                  <span>👤 {{ t.assigneeName || 'Unassigned' }}</span>
                  @if (t.dueDate) {
                    <span>📅 {{ t.dueDate | date: 'MMM d' }}</span>
                  }
                </div>
                @if (canDrag(t)) {
                  <div class="task-actions">
                    <button
                      type="button"
                      class="btn btn-primary btn-sm"
                      [disabled]="syncing() || doingTasks().length >= 1"
                      (click)="moveTask(t, 'DOING')"
                      [title]="doingTasks().length >= 1 ? 'Another task is already DOING' : 'Start working on this task'"
                    >
                      Start → Doing
                    </button>
                  </div>
                } @else {
                  <div class="readonly-hint">Assigned to another member</div>
                }
              </article>
            } @empty {
              <div class="col-empty">No pending tasks</div>
            }
          </div>
        </section>

        <!-- COLUMN 2: DOING (SINGLE ACTIVE TASK) -->
        <section class="column column-doing">
          <header class="col-header">
            <div class="col-title">
              <span class="dot dot-doing"></span>
              <h3>DOING</h3>
            </div>
            <span class="col-count" [class.count-full]="doingTasks().length >= 1">{{ doingTasks().length }} / 1</span>
          </header>

          <div
            class="col-body"
            cdkDropList
            id="col-DOING"
            [cdkDropListData]="doingTasks()"
            (cdkDropListDropped)="onDrop($event, 'DOING')"
          >
            @for (t of doingTasks(); track t.id) {
              <article class="task-card task-card-active" cdkDrag [cdkDragData]="t" [cdkDragDisabled]="!canDrag(t) || syncing()">
                <div class="task-top">
                  <span class="badge badge-brand">ACTIVE</span>
                  <span class="badge" [class.badge-danger]="t.priority === 'URGENT'" [class.badge-warning]="t.priority === 'HIGH'" [class.badge-info]="t.priority === 'MEDIUM'" [class.badge-neutral]="t.priority === 'LOW'">
                    {{ t.priority }}
                  </span>
                </div>
                <h4>{{ t.title }}</h4>
                @if (t.description) {
                  <p class="task-desc">{{ t.description }}</p>
                }
                <div class="task-meta">
                  <span>👤 <strong>{{ t.assigneeName || 'Unassigned' }}</strong></span>
                  @if (t.dueDate) {
                    <span>📅 {{ t.dueDate | date: 'MMM d' }}</span>
                  }
                </div>
                @if (canDrag(t)) {
                  <div class="task-actions">
                    <button type="button" class="btn btn-secondary btn-sm" [disabled]="syncing()" (click)="moveTask(t, 'TODO')">← Pause</button>
                    <button type="button" class="btn btn-primary btn-sm" [disabled]="syncing()" (click)="moveTask(t, 'DONE')">Complete ✓</button>
                  </div>
                }
              </article>
            } @empty {
              <div class="col-empty">Drop 1 task here to start</div>
            }
          </div>
        </section>

        <!-- COLUMN 3: DONE -->
        <section class="column">
          <header class="col-header">
            <div class="col-title">
              <span class="dot dot-done"></span>
              <h3>DONE</h3>
            </div>
            <span class="col-count">{{ doneTasks().length }}</span>
          </header>

          <div
            class="col-body"
            cdkDropList
            id="col-DONE"
            [cdkDropListData]="doneTasks()"
            (cdkDropListDropped)="onDrop($event, 'DONE')"
          >
            @for (t of doneTasks(); track t.id) {
              <article class="task-card task-card-done" cdkDrag [cdkDragData]="t" [cdkDragDisabled]="!isManagerOrSuper() || syncing()">
                <div class="task-top">
                  <span class="badge badge-success">COMPLETED</span>
                  <button type="button" class="history-btn" (click)="openHistory(t)">History</button>
                </div>
                <h4>{{ t.title }}</h4>
                <div class="task-meta">
                  <span>👤 {{ t.assigneeName || 'Unassigned' }}</span>
                  @if (t.completedAt) {
                    <span>✓ {{ t.completedAt | date: 'shortDate' }}</span>
                  }
                </div>
                @if (isManagerOrSuper()) {
                  <div class="task-actions">
                    <button type="button" class="btn btn-secondary btn-sm" [disabled]="syncing()" (click)="moveTask(t, 'TODO')">Reopen to To Do</button>
                  </div>
                }
              </article>
            } @empty {
              <div class="col-empty">No completed tasks yet</div>
            }
          </div>
        </section>
      </div>
    }

    @if (historyTask(); as ht) {
      <div class="modal-backdrop" (click)="historyTask.set(null)">
        <div class="modal-panel" (click)="$event.stopPropagation()">
          <div class="modal-header">
            <h3>Status History — {{ ht.title }}</h3>
            <button type="button" class="btn btn-ghost btn-sm" (click)="historyTask.set(null)">✕</button>
          </div>
          @if (historyItems().length === 0) {
            <p style="color:var(--text-muted)">No history entries.</p>
          } @else {
            <div style="display:flex;flex-direction:column;gap:10px">
              @for (h of historyItems(); track h.id) {
                <div class="history-row">
                  <div>
                    <strong>{{ h.fromStatus || 'NEW' }} → {{ h.toStatus }}</strong>
                    @if (h.note) {
                      <div style="font-size:12.5px;color:var(--text-secondary)">{{ h.note }}</div>
                    }
                  </div>
                  <div style="text-align:right;font-size:11.5px;color:var(--text-muted)">
                    <div>{{ h.changedByName || 'User' }}</div>
                    <div>{{ h.changedAt | date: 'short' }}</div>
                  </div>
                </div>
              }
            </div>
          }
        </div>
      </div>
    }
  `,
  styles: [`
    .wip-banner {
      padding: 11px 16px;
      border-radius: var(--radius-md);
      font-size: 13px;
      margin-bottom: 18px;
      border: 1px solid;
    }
    .wip-active {
      background: var(--brand-soft);
      border-color: #c7d2fe;
      color: var(--brand-text);
    }
    .wip-open {
      background: var(--success-soft);
      border-color: #a7f3d0;
      color: #065f46;
    }

    .board {
      display: grid;
      grid-template-columns: repeat(3, minmax(290px, 1fr));
      gap: 18px;
      align-items: start;
      overflow-x: auto;
      padding-bottom: 8px;
    }
    .column {
      background: #eef1f6;
      border: 1px solid var(--border-color);
      border-radius: var(--radius-lg);
      padding: 14px;
      min-height: 460px;
      display: flex;
      flex-direction: column;
    }
    .column-doing {
      background: #eef2ff;
      border-color: #c7d2fe;
    }
    .col-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      margin-bottom: 12px;
      padding: 0 2px;
    }
    .col-title { display: flex; align-items: center; gap: 8px; }
    .col-title h3 { font-size: 13px; font-weight: 700; letter-spacing: 0.04em; color: var(--text-primary); }
    .dot { width: 9px; height: 9px; border-radius: 50%; }
    .dot-todo { background: #64748b; }
    .dot-doing { background: var(--brand); }
    .dot-done { background: var(--success); }
    .col-count {
      font-size: 11.5px;
      font-weight: 700;
      background: #fff;
      color: var(--text-secondary);
      border: 1px solid var(--border-color);
      padding: 2px 8px;
      border-radius: 999px;
    }
    .col-count.count-full {
      background: var(--brand);
      color: #fff;
      border-color: var(--brand);
    }
    .col-body {
      flex: 1;
      display: flex;
      flex-direction: column;
      gap: 10px;
      min-height: 360px;
    }
    .col-empty {
      border: 1.5px dashed var(--border-strong);
      border-radius: var(--radius-md);
      padding: 28px 12px;
      text-align: center;
      font-size: 12.5px;
      color: var(--text-muted);
    }

    .task-card {
      background: var(--bg-surface);
      border: 1px solid var(--border-color);
      border-radius: var(--radius-md);
      padding: 13px;
      box-shadow: var(--shadow-sm);
      cursor: grab;
      transition: box-shadow 0.15s ease, transform 0.15s ease;
    }
    .task-card:active { cursor: grabbing; }
    .task-card:hover { box-shadow: var(--shadow-md); }
    .task-card-active { border-color: var(--brand); border-width: 1.5px; }
    .task-card-done { opacity: 0.9; }
    .task-top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; }
    .task-card h4 { font-size: 14px; font-weight: 600; color: var(--text-primary); margin-bottom: 4px; }
    .task-desc { font-size: 12.5px; color: var(--text-secondary); margin-bottom: 10px; display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical; overflow: hidden; }
    .task-meta { display: flex; flex-wrap: wrap; justify-content: space-between; gap: 6px; font-size: 12px; color: var(--text-muted); margin-top: 8px; }
    .task-actions { display: flex; gap: 6px; margin-top: 10px; padding-top: 10px; border-top: 1px solid var(--border-color); }
    .readonly-hint { font-size: 11px; color: var(--text-muted); margin-top: 8px; font-style: italic; }
    .history-btn {
      border: none;
      background: transparent;
      color: var(--brand);
      font-size: 11.5px;
      font-weight: 600;
      cursor: pointer;
      padding: 0;
    }
    .history-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 10px 12px;
      border: 1px solid var(--border-color);
      border-radius: var(--radius-sm);
      background: var(--bg-subtle);
    }
    .cdk-drag-preview { box-shadow: var(--shadow-lg); border-radius: var(--radius-md); opacity: 0.96; }
    .cdk-drag-placeholder { opacity: 0.35; }
    .cdk-drag-animating { transition: transform 180ms ease; }
  `],
})
export class KanbanBoardComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly auth = inject(AuthService);
  private readonly projectApi = inject(ProjectApiService);
  private readonly taskApi = inject(TaskApiService);
  private readonly toast = inject(ToastService);

  projectId = '';
  readonly loading = signal(true);
  readonly syncing = signal(false);
  readonly project = signal<ProjectDto | null>(null);
  readonly tasks = signal<TaskDto[]>([]);
  readonly historyTask = signal<TaskDto | null>(null);
  readonly historyItems = signal<TaskHistoryDto[]>([]);

  readonly todoTasks = computed(() => this.tasks().filter((t) => t.status === 'TODO'));
  readonly doingTasks = computed(() => this.tasks().filter((t) => t.status === 'DOING'));
  readonly doneTasks = computed(() => this.tasks().filter((t) => t.status === 'DONE'));
  readonly activeDoingTask = computed(() => this.doingTasks()[0] ?? null);

  readonly isManagerOrSuper = computed(() => {
    const u = this.auth.user();
    const p = this.project();
    if (!u || !p) return false;
    return u.roles.includes('SUPER_ADMIN') || p.managerId === u.id;
  });

  ngOnInit(): void {
    this.projectId = this.route.snapshot.paramMap.get('id') ?? '';
    this.refresh();
  }

  refresh(): void {
    this.syncing.set(true);
    this.projectApi.getById(this.projectId).subscribe({
      next: (p) => this.project.set(p),
      error: (err) => this.toast.error('Failed to load project', extractApiErrorMessage(err)),
    });
    this.taskApi.listByProject(this.projectId).subscribe({
      next: (list) => {
        this.tasks.set(list);
        this.loading.set(false);
        this.syncing.set(false);
      },
      error: (err) => {
        this.toast.error('Failed to load Kanban tasks', extractApiErrorMessage(err));
        this.loading.set(false);
        this.syncing.set(false);
      },
    });
  }

  canDrag(task: TaskDto): boolean {
    if (this.isManagerOrSuper()) return true;
    const uid = this.auth.user()?.id;
    return !!uid && task.assigneeId === uid;
  }

  onDrop(event: CdkDragDrop<TaskDto[]>, targetStatus: TaskStatus): void {
    const task = event.item.data as TaskDto;
    if (!task || task.status === targetStatus) return;
    this.moveTask(task, targetStatus);
  }

  moveTask(task: TaskDto, targetStatus: TaskStatus): void {
    if (targetStatus === 'DOING' && this.doingTasks().some((d) => d.id !== task.id)) {
      const active = this.activeDoingTask();
      this.toast.warning(
        'Only one DOING task allowed per project',
        active
          ? `"${active.title}" (${active.assigneeName || 'Unassigned'}) is currently active. Complete or pause it first.`
          : 'Complete or pause the active task first.'
      );
      return;
    }

    if (task.status === 'TODO' && targetStatus === 'DONE') {
      this.toast.warning('Invalid transition', 'Move a task to DOING before marking it DONE.');
      return;
    }

    if (task.status === 'DONE' && targetStatus !== 'TODO') {
      this.toast.warning('Invalid transition', 'Reopen completed tasks back to TO DO first.');
      return;
    }

    this.syncing.set(true);
    this.taskApi.updateStatus(task.id, targetStatus, task.version).subscribe({
      next: () => {
        this.toast.success('Task updated', `"${task.title}" moved to ${targetStatus}.`);
        this.refresh();
      },
      error: (err: unknown) => {
        if (err instanceof HttpErrorResponse && err.status === 409) {
          this.toast.warning('Conflict — Board Reloaded', extractApiErrorMessage(err, 'Another task is already DOING.'));
        } else {
          this.toast.error('Update failed', extractApiErrorMessage(err));
        }
        // Always re-sync with authoritative PostgreSQL state on conflict/error
        this.refresh();
      },
    });
  }

  openHistory(task: TaskDto): void {
    this.historyTask.set(task);
    this.historyItems.set([]);
    this.taskApi.history(task.id).subscribe({
      next: (items) => this.historyItems.set(items),
      error: (err) => this.toast.error('Failed to load history', extractApiErrorMessage(err)),
    });
  }
}
