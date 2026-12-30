import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../core/auth.service';
import { extractApiErrorMessage } from '../../core/auth.interceptor';
import { ToastService } from '../../core/toast.service';
import { PaginationMeta, UserDto } from '../../models/api.models';
import { UserApiService } from '../../services/api.services';
import { ConfirmDialogComponent } from '../../shared/confirm-dialog.component';

@Component({
  selector: 'app-users',
  standalone: true,
  imports: [ReactiveFormsModule, FormsModule, DatePipe, ConfirmDialogComponent],
  template: `
    <div class="page-header">
      <div>
        <h1 class="page-title">User Management</h1>
        <p class="page-subtitle">Create accounts, assign roles, and manage organizational access</p>
      </div>
      <button type="button" class="btn btn-primary" (click)="openCreate()">+ New User</button>
    </div>

    <div class="card">
      <div class="toolbar">
        <input class="input" type="text" placeholder="Search name or email..." [(ngModel)]="search" (keyup.enter)="load(1)" />
        <select class="select" [(ngModel)]="roleFilter" (change)="load(1)">
          <option value="">All roles</option>
          @if (auth.hasExactRole('SUPER_ADMIN')) {
            <option value="SUPER_ADMIN">Super Admin</option>
            <option value="ADMIN">Admin</option>
          }
          <option value="PROJECT_MANAGER">Project Manager</option>
          <option value="EMPLOYEE">Employee</option>
        </select>
        <select class="select" [(ngModel)]="activeFilter" (change)="load(1)">
          <option value="">Any status</option>
          <option value="true">Active</option>
          <option value="false">Inactive</option>
        </select>
        <button type="button" class="btn btn-secondary" (click)="load(1)">Filter</button>
      </div>

      @if (loading()) {
        <p style="color: var(--text-muted)">Loading users...</p>
      } @else if (users().length === 0) {
        <div class="empty-state">
          <h4>No users found</h4>
          <p>Try adjusting filters or create a new account.</p>
        </div>
      } @else {
        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>Name</th>
                <th>Email</th>
                <th>Role(s)</th>
                <th>Status</th>
                <th>Last Login</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              @for (u of users(); track u.id) {
                <tr>
                  <td><strong>{{ u.fullName }}</strong></td>
                  <td>{{ u.email }}</td>
                  <td>
                    @for (r of u.roles; track r) {
                      <span class="badge badge-brand" style="margin-right:4px">{{ r }}</span>
                    }
                  </td>
                  <td>
                    <span class="badge" [class.badge-success]="u.isActive" [class.badge-danger]="!u.isActive">
                      {{ u.isActive ? 'Active' : 'Deactivated' }}
                    </span>
                  </td>
                  <td>{{ u.lastLoginAt ? (u.lastLoginAt | date: 'short') : 'Never' }}</td>
                  <td>
                    <div style="display:flex;gap:6px;flex-wrap:wrap">
                      <button type="button" class="btn btn-secondary btn-sm" (click)="openEditRole(u)">Change Role</button>
                      @if (u.isActive && u.id !== auth.user()?.id) {
                        <button type="button" class="btn btn-secondary btn-sm" style="color:#b45309;border-color:#fcd34d" (click)="confirmDeactivate.set(u)">Deactivate</button>
                      }
                      @if (auth.hasExactRole('SUPER_ADMIN') && u.id !== auth.user()?.id && !u.roles.includes('SUPER_ADMIN')) {
                        <button type="button" class="btn btn-danger btn-sm" (click)="confirmDelete.set(u)">Delete</button>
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
            <span>Page {{ m.page }} of {{ m.totalPages }} ({{ m.total }} users)</span>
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
            <h3>Create User Account</h3>
            <button type="button" class="btn btn-ghost btn-sm" (click)="createOpen.set(false)">✕</button>
          </div>
          <form [formGroup]="createForm" (ngSubmit)="submitCreate()">
            @if (createError()) {
              <div class="alert-inline" role="alert">{{ createError() }}</div>
            }
            <div class="form-field">
              <label>Full Name</label>
              <input class="input" formControlName="fullName" placeholder="Jane Doe" />
              @if (createForm.controls.fullName.touched && createForm.controls.fullName.invalid) {
                <span class="field-error">Full name is required.</span>
              }
            </div>
            <div class="form-field">
              <label>Email</label>
              <input class="input" type="email" formControlName="email" placeholder="jane@company.com" />
              @if (createForm.controls.email.touched && createForm.controls.email.invalid) {
                <span class="field-error">Enter a valid email address.</span>
              }
            </div>
            <div class="form-field">
              <label>Temporary Password</label>
              <div style="display:flex;gap:6px">
                <input
                  class="input"
                  [type]="showPassword() ? 'text' : 'password'"
                  formControlName="password"
                  placeholder="StrongPass123!"
                  autocomplete="new-password"
                />
                <button type="button" class="btn btn-secondary btn-sm" (click)="showPassword.set(!showPassword())">
                  {{ showPassword() ? 'Hide' : 'Show' }}
                </button>
              </div>
              <ul class="pwd-rules">
                <li [class.ok]="hasMinLength()">{{ hasMinLength() ? '✓' : '•' }} At least 10 characters</li>
                <li [class.ok]="hasUpper()">{{ hasUpper() ? '✓' : '•' }} At least one uppercase letter (A–Z)</li>
                <li [class.ok]="hasLower()">{{ hasLower() ? '✓' : '•' }} At least one lowercase letter (a–z)</li>
                <li [class.ok]="hasDigit()">{{ hasDigit() ? '✓' : '•' }} At least one number (0–9)</li>
              </ul>
            </div>
            <div class="form-field">
              <label>Primary Role</label>
              <select class="select" formControlName="role">
                @if (auth.hasExactRole('SUPER_ADMIN')) {
                  <option value="SUPER_ADMIN">Super Admin</option>
                  <option value="ADMIN">Admin</option>
                }
                <option value="PROJECT_MANAGER">Project Manager</option>
                <option value="EMPLOYEE">Employee</option>
              </select>
            </div>
            <div class="modal-footer">
              <button type="button" class="btn btn-secondary" (click)="createOpen.set(false)">Cancel</button>
              <button type="submit" class="btn btn-primary" [disabled]="createForm.invalid || saving()">
                {{ saving() ? 'Creating...' : 'Create User' }}
              </button>
            </div>
          </form>
        </div>
      </div>
    }

    @if (editingUser(); as eu) {
      <div class="modal-backdrop" (click)="editingUser.set(null)">
        <div class="modal-panel" style="max-width:420px" (click)="$event.stopPropagation()">
          <div class="modal-header">
            <h3>Update Role — {{ eu.fullName }}</h3>
          </div>
          <div class="form-field">
            <label>Role</label>
            <select class="select" [(ngModel)]="selectedRole">
              @if (auth.hasExactRole('SUPER_ADMIN')) {
                <option value="SUPER_ADMIN">Super Admin</option>
                <option value="ADMIN">Admin</option>
              }
              <option value="PROJECT_MANAGER">Project Manager</option>
              <option value="EMPLOYEE">Employee</option>
            </select>
          </div>
          <div class="modal-footer">
            <button type="button" class="btn btn-secondary" (click)="editingUser.set(null)">Cancel</button>
            <button type="button" class="btn btn-primary" [disabled]="saving()" (click)="submitRoleUpdate()">Save Role</button>
          </div>
        </div>
      </div>
    }

    <app-confirm-dialog
      [open]="confirmDeactivate() !== null"
      title="Deactivate User"
      [message]="'Deactivate ' + (confirmDeactivate()?.fullName || '') + '? All active sessions will be revoked immediately.'"
      confirmLabel="Deactivate"
      (confirmed)="doDeactivate()"
      (cancelled)="confirmDeactivate.set(null)"
    />

    <app-confirm-dialog
      [open]="confirmDelete() !== null"
      title="Permanently Delete User"
      [message]="'Permanently delete ' + (confirmDelete()?.fullName || '') + ' (' + (confirmDelete()?.email || '') + ')? This cannot be undone. Users referenced by projects, tasks, or audit history cannot be deleted and should be deactivated instead.'"
      confirmLabel="Delete Permanently"
      (confirmed)="doDelete()"
      (cancelled)="confirmDelete.set(null)"
    />
  `,
  styles: [`
    .alert-inline {
      background: var(--danger-soft);
      border: 1px solid #fecaca;
      color: #991b1b;
      border-radius: var(--radius-sm);
      padding: 9px 12px;
      font-size: 12.5px;
      margin-bottom: 14px;
    }
    .pwd-rules {
      list-style: none;
      padding: 0;
      margin: 6px 0 0;
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 3px 10px;
      font-size: 11.5px;
      color: var(--text-muted);
    }
    .pwd-rules li.ok {
      color: var(--success);
      font-weight: 600;
    }
  `],
})
export class UsersComponent implements OnInit {
  readonly auth = inject(AuthService);
  private readonly userApi = inject(UserApiService);
  private readonly toast = inject(ToastService);
  private readonly fb = inject(FormBuilder);

  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly users = signal<UserDto[]>([]);
  readonly meta = signal<PaginationMeta | null>(null);
  readonly createOpen = signal(false);
  readonly showPassword = signal(false);
  readonly createError = signal<string | null>(null);
  readonly editingUser = signal<UserDto | null>(null);
  readonly confirmDeactivate = signal<UserDto | null>(null);
  readonly confirmDelete = signal<UserDto | null>(null);

  search = '';
  roleFilter = '';
  activeFilter = '';
  selectedRole = 'EMPLOYEE';

  readonly createForm = this.fb.nonNullable.group({
    fullName: ['', [Validators.required]],
    email: ['', [Validators.required, Validators.email]],
    password: [
      '',
      [
        Validators.required,
        Validators.minLength(10),
        Validators.pattern(/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).+$/),
      ],
    ],
    role: ['EMPLOYEE', [Validators.required]],
  });

  private passwordValue(): string {
    return this.createForm.controls.password.value || '';
  }
  hasMinLength(): boolean { return this.passwordValue().length >= 10; }
  hasUpper(): boolean { return /[A-Z]/.test(this.passwordValue()); }
  hasLower(): boolean { return /[a-z]/.test(this.passwordValue()); }
  hasDigit(): boolean { return /\d/.test(this.passwordValue()); }

  ngOnInit(): void {
    this.load(1);
  }

  load(page: number): void {
    this.loading.set(true);
    this.userApi.list({ page, pageSize: 15, search: this.search, role: this.roleFilter, isActive: this.activeFilter }).subscribe({
      next: (res) => {
        this.users.set(res.data);
        this.meta.set(res.meta ?? null);
        this.loading.set(false);
      },
      error: (err) => {
        this.toast.error('Failed to load users', extractApiErrorMessage(err));
        this.loading.set(false);
      },
    });
  }

  openCreate(): void {
    this.createForm.reset({ fullName: '', email: '', password: '', role: 'EMPLOYEE' });
    this.showPassword.set(false);
    this.createError.set(null);
    this.createOpen.set(true);
  }

  submitCreate(): void {
    if (this.createForm.invalid) return;
    this.saving.set(true);
    this.createError.set(null);
    const v = this.createForm.getRawValue();
    this.userApi.create({ fullName: v.fullName, email: v.email, password: v.password, roles: [v.role] }).subscribe({
      next: () => {
        this.saving.set(false);
        this.createOpen.set(false);
        this.toast.success('User created', `${v.email} has been added.`);
        this.load(1);
      },
      error: (err) => {
        const msg = extractApiErrorMessage(err);
        this.saving.set(false);
        this.createError.set(msg);
        this.toast.error('Could not create user', msg);
      },
    });
  }

  openEditRole(user: UserDto): void {
    this.selectedRole = user.roles[0] ?? 'EMPLOYEE';
    this.editingUser.set(user);
  }

  submitRoleUpdate(): void {
    const target = this.editingUser();
    if (!target) return;
    this.saving.set(true);
    this.userApi.updateRoles(target.id, [this.selectedRole]).subscribe({
      next: () => {
        this.saving.set(false);
        this.editingUser.set(null);
        this.toast.success('Role updated', `${target.fullName} is now ${this.selectedRole}.`);
        this.load(this.meta()?.page ?? 1);
      },
      error: (err) => {
        this.saving.set(false);
        this.toast.error('Failed to update role', extractApiErrorMessage(err));
      },
    });
  }

  doDeactivate(): void {
    const target = this.confirmDeactivate();
    if (!target) return;
    this.userApi.deactivate(target.id).subscribe({
      next: () => {
        this.confirmDeactivate.set(null);
        this.toast.success('User deactivated', `${target.fullName}'s access has been revoked.`);
        this.load(this.meta()?.page ?? 1);
      },
      error: (err) => {
        this.confirmDeactivate.set(null);
        this.toast.error('Deactivation failed', extractApiErrorMessage(err));
      },
    });
  }

  doDelete(): void {
    const target = this.confirmDelete();
    if (!target) return;
    this.userApi.deletePermanent(target.id).subscribe({
      next: () => {
        this.confirmDelete.set(null);
        this.toast.success('User deleted', `${target.fullName} has been permanently removed.`);
        this.load(this.meta()?.page ?? 1);
      },
      error: (err) => {
        this.confirmDelete.set(null);
        this.toast.error('Could not delete user', extractApiErrorMessage(err));
      },
    });
  }
}
