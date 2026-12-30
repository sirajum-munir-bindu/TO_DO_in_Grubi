import { Component, computed, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { ToastContainerComponent } from '../shared/toast-container.component';

interface NavLinkItem {
  label: string;
  route: string;
  icon: string;
  visible: boolean;
}

@Component({
  selector: 'app-shell-layout',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, ToastContainerComponent],
  template: `
    <div class="shell" [class.drawer-open]="drawerOpen()">
      <aside class="sidebar">
        <div class="brand">
          <div class="brand-mark">ET</div>
          <div>
            <div class="brand-name">ETPM Suite</div>
            <div class="brand-tag">Task &amp; Project Control</div>
          </div>
        </div>

        <nav class="nav">
          @for (item of navItems(); track item.route) {
            @if (item.visible) {
              <a
                [routerLink]="item.route"
                routerLinkActive="active"
                class="nav-item"
                (click)="drawerOpen.set(false)"
              >
                <span class="nav-dot">{{ item.icon }}</span>
                <span>{{ item.label }}</span>
              </a>
            }
          }
        </nav>

        <div class="sidebar-footer">
          @if (auth.user(); as u) {
            <div class="user-card">
              <div class="avatar">{{ initials(u.fullName) }}</div>
              <div class="user-meta">
                <div class="user-name">{{ u.fullName }}</div>
                <div class="user-role">{{ formatRole(u.roles[0] || '') }}</div>
              </div>
            </div>
          }
          <button type="button" class="btn-logout" (click)="logout()">Sign out</button>
        </div>
      </aside>

      @if (drawerOpen()) {
        <div class="drawer-backdrop" (click)="drawerOpen.set(false)"></div>
      }

      <div class="main">
        <header class="topbar">
          <button type="button" class="menu-btn" (click)="drawerOpen.set(!drawerOpen())" aria-label="Toggle menu">☰</button>
          <div class="topbar-right">
            @if (auth.user(); as u) {
              <span class="badge badge-brand">{{ formatRole(u.roles[0] || 'USER') }}</span>
              <span class="topbar-email">{{ u.email }}</span>
            }
          </div>
        </header>

        <main class="content">
          <router-outlet />
        </main>
      </div>
    </div>
    <app-toast-container />
  `,
  styles: [`
    .shell {
      display: flex;
      min-height: 100vh;
    }
    .sidebar {
      width: 256px;
      flex-shrink: 0;
      background: var(--bg-sidebar);
      color: var(--text-inverse);
      display: flex;
      flex-direction: column;
      padding: 18px 14px;
      position: sticky;
      top: 0;
      height: 100vh;
    }
    .brand {
      display: flex;
      align-items: center;
      gap: 11px;
      padding: 6px 8px 20px;
      border-bottom: 1px solid rgba(255, 255, 255, 0.08);
      margin-bottom: 16px;
    }
    .brand-mark {
      width: 36px;
      height: 36px;
      border-radius: 9px;
      background: var(--brand);
      display: grid;
      place-items: center;
      font-weight: 700;
      font-size: 13px;
      letter-spacing: 0.02em;
    }
    .brand-name { font-size: 15px; font-weight: 700; }
    .brand-tag { font-size: 11px; color: #94a3b8; }

    .nav {
      display: flex;
      flex-direction: column;
      gap: 4px;
      flex: 1;
      overflow-y: auto;
    }
    .nav-item {
      display: flex;
      align-items: center;
      gap: 10px;
      padding: 9px 12px;
      border-radius: var(--radius-sm);
      color: #cbd5e1;
      font-size: 13.5px;
      font-weight: 500;
      text-decoration: none;
      transition: background 0.15s ease, color 0.15s ease;
    }
    .nav-item:hover { background: var(--bg-sidebar-hover); color: #fff; text-decoration: none; }
    .nav-item.active { background: var(--brand); color: #fff; font-weight: 600; }
    .nav-dot { width: 18px; text-align: center; font-size: 14px; opacity: 0.9; }

    .sidebar-footer {
      border-top: 1px solid rgba(255, 255, 255, 0.08);
      padding-top: 14px;
      display: flex;
      flex-direction: column;
      gap: 10px;
    }
    .user-card { display: flex; align-items: center; gap: 10px; padding: 4px; }
    .avatar {
      width: 34px;
      height: 34px;
      border-radius: 999px;
      background: #334155;
      color: #fff;
      font-size: 12px;
      font-weight: 700;
      display: grid;
      place-items: center;
      flex-shrink: 0;
    }
    .user-meta { min-width: 0; }
    .user-name { font-size: 13px; font-weight: 600; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
    .user-role { font-size: 11px; color: #94a3b8; }
    .btn-logout {
      width: 100%;
      padding: 8px 10px;
      border-radius: var(--radius-sm);
      border: 1px solid rgba(255, 255, 255, 0.14);
      background: transparent;
      color: #e2e8f0;
      font-size: 12.5px;
      font-weight: 600;
      cursor: pointer;
      font-family: inherit;
    }
    .btn-logout:hover { background: rgba(255, 255, 255, 0.08); }

    .main {
      flex: 1;
      min-width: 0;
      display: flex;
      flex-direction: column;
    }
    .topbar {
      height: 58px;
      background: var(--bg-surface);
      border-bottom: 1px solid var(--border-color);
      padding: 0 24px;
      display: flex;
      align-items: center;
      justify-content: space-between;
      position: sticky;
      top: 0;
      z-index: 20;
    }
    .menu-btn {
      display: none;
      border: 1px solid var(--border-color);
      background: var(--bg-surface);
      border-radius: var(--radius-sm);
      padding: 5px 10px;
      font-size: 16px;
      cursor: pointer;
    }
    .topbar-right { display: flex; align-items: center; gap: 12px; margin-left: auto; }
    .topbar-email { font-size: 12.5px; color: var(--text-muted); }

    .content {
      padding: 24px;
      max-width: 1380px;
      width: 100%;
      margin: 0 auto;
    }

    .drawer-backdrop { display: none; }

    @media (max-width: 900px) {
      .sidebar {
        position: fixed;
        left: -270px;
        z-index: 100;
        transition: left 0.2s ease;
      }
      .shell.drawer-open .sidebar { left: 0; }
      .shell.drawer-open .drawer-backdrop {
        display: block;
        position: fixed;
        inset: 0;
        background: rgba(15, 23, 42, 0.45);
        z-index: 90;
      }
      .menu-btn { display: inline-flex; }
      .topbar-email { display: none; }
      .content { padding: 16px; }
    }
  `],
})
export class AppShellLayoutComponent {
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  readonly drawerOpen = signal(false);

  readonly navItems = computed<NavLinkItem[]>(() => {
    const u = this.auth.user();
    if (!u) return [];
    const isSuper = u.roles.includes('SUPER_ADMIN');
    const isAdmin = u.roles.includes('ADMIN');
    const isMgr = u.roles.includes('PROJECT_MANAGER');
    const isEmp = u.roles.includes('EMPLOYEE');

    return [
      { label: 'Super Admin', route: '/dashboard/super-admin', icon: '◈', visible: isSuper },
      { label: 'Admin Overview', route: '/dashboard/admin', icon: '▦', visible: isSuper || isAdmin },
      { label: 'Manager Desk', route: '/dashboard/manager', icon: '◫', visible: isSuper || isMgr },
      { label: 'My Workspace', route: '/dashboard/employee', icon: '◪', visible: isEmp || (!isSuper && !isAdmin && !isMgr) },
      { label: 'Projects', route: '/projects', icon: '▣', visible: true },
      { label: 'Users', route: '/users', icon: '◉', visible: this.auth.hasPermission('users:read_all') },
      { label: 'Roles & Access', route: '/roles', icon: '⛨', visible: isSuper },
      { label: 'Audit & Settings', route: '/system', icon: '≡', visible: isSuper },
    ];
  });

  initials(name: string): string {
    return name
      .split(' ')
      .filter(Boolean)
      .slice(0, 2)
      .map((s) => s[0].toUpperCase())
      .join('') || 'U';
  }

  formatRole(role: string): string {
    return role.replace(/_/g, ' ').replace(/\b\w/g, (c) => c.toUpperCase());
  }

  logout(): void {
    this.auth.logout().subscribe(() => this.router.navigate(['/login']));
  }
}
