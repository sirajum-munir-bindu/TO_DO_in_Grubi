import { Routes } from '@angular/router';
import { authGuard, guestGuard, roleGuard } from './core/auth.guards';
import { AppShellLayoutComponent } from './layouts/app-shell.layout';

export const routes: Routes = [
  {
    path: 'login',
    canActivate: [guestGuard],
    loadComponent: () => import('./features/auth/login.component').then((m) => m.LoginComponent),
  },
  {
    path: '',
    component: AppShellLayoutComponent,
    canActivate: [authGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard/employee' },
      {
        path: 'dashboard/super-admin',
        canActivate: [roleGuard('SUPER_ADMIN')],
        loadComponent: () =>
          import('./features/dashboards/super-admin-dashboard.component').then((m) => m.SuperAdminDashboardComponent),
      },
      {
        path: 'dashboard/admin',
        canActivate: [roleGuard('SUPER_ADMIN', 'ADMIN')],
        loadComponent: () =>
          import('./features/dashboards/admin-dashboard.component').then((m) => m.AdminDashboardComponent),
      },
      {
        path: 'dashboard/manager',
        canActivate: [roleGuard('SUPER_ADMIN', 'PROJECT_MANAGER')],
        loadComponent: () =>
          import('./features/dashboards/manager-dashboard.component').then((m) => m.ManagerDashboardComponent),
      },
      {
        path: 'dashboard/employee',
        loadComponent: () =>
          import('./features/dashboards/employee-dashboard.component').then((m) => m.EmployeeDashboardComponent),
      },
      {
        path: 'users',
        canActivate: [roleGuard('SUPER_ADMIN', 'ADMIN')],
        loadComponent: () => import('./features/users/users.component').then((m) => m.UsersComponent),
      },
      {
        path: 'roles',
        canActivate: [roleGuard('SUPER_ADMIN')],
        loadComponent: () => import('./features/users/roles.component').then((m) => m.RolesComponent),
      },
      {
        path: 'system',
        canActivate: [roleGuard('SUPER_ADMIN')],
        loadComponent: () => import('./features/users/system.component').then((m) => m.SystemComponent),
      },
      {
        path: 'projects',
        loadComponent: () =>
          import('./features/projects/projects-list.component').then((m) => m.ProjectsListComponent),
      },
      {
        path: 'projects/:id',
        loadComponent: () =>
          import('./features/projects/project-detail.component').then((m) => m.ProjectDetailComponent),
      },
      {
        path: 'projects/:id/kanban',
        loadComponent: () =>
          import('./features/kanban/kanban-board.component').then((m) => m.KanbanBoardComponent),
      },
    ],
  },
  { path: '**', redirectTo: 'login' },
];
