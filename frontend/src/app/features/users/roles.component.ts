import { Component, OnInit, inject, signal } from '@angular/core';
import { extractApiErrorMessage } from '../../core/auth.interceptor';
import { ToastService } from '../../core/toast.service';
import { PermissionDto, RoleDto } from '../../models/api.models';
import { RoleApiService } from '../../services/api.services';

@Component({
  selector: 'app-roles',
  standalone: true,
  template: `
    <div class="page-header">
      <div>
        <h1 class="page-title">Roles &amp; Permissions</h1>
        <p class="page-subtitle">RBAC permission catalog enforced on every backend API endpoint</p>
      </div>
    </div>

    @if (loading()) {
      <div class="card">Loading roles...</div>
    } @else {
      <div class="roles-grid">
        @for (r of roles(); track r.id) {
          <div class="card">
            <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px">
              <h3>{{ r.name }}</h3>
              <span class="badge" [class.badge-brand]="r.isSystem" [class.badge-neutral]="!r.isSystem">
                {{ r.isSystem ? 'System' : 'Custom' }}
              </span>
            </div>
            <p style="font-size:12.5px;color:var(--text-secondary);margin-bottom:12px">{{ r.description || r.code }}</p>
            <div style="display:flex;flex-wrap:wrap;gap:5px">
              @for (p of r.permissions; track p) {
                <span class="badge badge-info">{{ p }}</span>
              }
            </div>
          </div>
        }
      </div>

      <div class="card" style="margin-top:20px">
        <h3 style="margin-bottom:12px">All Permissions ({{ permissions().length }})</h3>
        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>Code</th>
                <th>Resource</th>
                <th>Action</th>
                <th>Description</th>
              </tr>
            </thead>
            <tbody>
              @for (p of permissions(); track p.id) {
                <tr>
                  <td><code>{{ p.code }}</code></td>
                  <td>{{ p.resource }}</td>
                  <td>{{ p.action }}</td>
                  <td>{{ p.description }}</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      </div>
    }
  `,
  styles: [`
    .roles-grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
      gap: 16px;
    }
  `],
})
export class RolesComponent implements OnInit {
  private readonly api = inject(RoleApiService);
  private readonly toast = inject(ToastService);

  readonly loading = signal(true);
  readonly roles = signal<RoleDto[]>([]);
  readonly permissions = signal<PermissionDto[]>([]);

  ngOnInit(): void {
    this.api.list().subscribe({
      next: (roles) => {
        this.roles.set(roles);
        this.loading.set(false);
      },
      error: (err) => {
        this.toast.error('Failed to load roles', extractApiErrorMessage(err));
        this.loading.set(false);
      },
    });
    this.api.listPermissions().subscribe({ next: (p) => this.permissions.set(p) });
  }
}
