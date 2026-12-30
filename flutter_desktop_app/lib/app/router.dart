import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../features/authentication/auth_controller.dart';
import '../features/authentication/login_screen.dart';
import '../features/dashboard/admin_dashboard_screen.dart';
import '../features/dashboard/employee_dashboard_screen.dart';
import '../features/dashboard/manager_dashboard_screen.dart';
import '../features/dashboard/super_admin_dashboard_screen.dart';
import '../features/kanban/kanban_board_screen.dart';
import '../features/projects/project_detail_screen.dart';
import '../features/projects/projects_list_screen.dart';
import '../features/roles/roles_screen.dart';
import '../features/system/system_screen.dart';
import '../features/users/users_screen.dart';
import 'app_shell.dart';

class _RouterNotifier extends ChangeNotifier {
  final Ref _ref;
  _RouterNotifier(this._ref) {
    _ref.listen<AuthState>(authControllerProvider, (_, __) => notifyListeners());
  }
}

final routerProvider = Provider<GoRouter>((ref) {
  final notifier = _RouterNotifier(ref);

  return GoRouter(
    initialLocation: '/login',
    refreshListenable: notifier,
    redirect: (context, state) {
      final auth = ref.read(authControllerProvider);
      if (!auth.initialized) return null;

      final loc = state.matchedLocation;
      final isLogin = loc == '/login';

      if (!auth.isAuthenticated) {
        return isLogin ? null : '/login';
      }

      final user = auth.user!;
      if (isLogin || loc == '/') {
        return user.defaultDashboardRoute;
      }

      // Role-based route guards matching frontend/src/app/app.routes.ts
      if ((loc == '/dashboard/super-admin' || loc == '/roles' || loc == '/system') && !user.isSuperAdmin) {
        return user.defaultDashboardRoute;
      }
      if ((loc == '/dashboard/admin' || loc == '/users') && !user.hasRole('ADMIN')) {
        return user.defaultDashboardRoute;
      }
      if (loc == '/dashboard/manager' && !user.hasRole('PROJECT_MANAGER')) {
        return user.defaultDashboardRoute;
      }
      return null;
    },
    routes: [
      GoRoute(
        path: '/login',
        builder: (_, __) => const LoginScreen(),
      ),
      ShellRoute(
        builder: (context, state, child) => AppShell(
          currentLocation: state.matchedLocation,
          child: child,
        ),
        routes: [
          GoRoute(path: '/dashboard/super-admin', builder: (_, __) => const SuperAdminDashboardScreen()),
          GoRoute(path: '/dashboard/admin', builder: (_, __) => const AdminDashboardScreen()),
          GoRoute(path: '/dashboard/manager', builder: (_, __) => const ManagerDashboardScreen()),
          GoRoute(path: '/dashboard/employee', builder: (_, __) => const EmployeeDashboardScreen()),
          GoRoute(path: '/projects', builder: (_, __) => const ProjectsListScreen()),
          GoRoute(
            path: '/projects/:id',
            builder: (_, state) => ProjectDetailScreen(projectId: state.pathParameters['id']!),
          ),
          GoRoute(
            path: '/projects/:id/kanban',
            builder: (_, state) => KanbanBoardScreen(projectId: state.pathParameters['id']!),
          ),
          GoRoute(path: '/users', builder: (_, __) => const UsersScreen()),
          GoRoute(path: '/roles', builder: (_, __) => const RolesScreen()),
          GoRoute(path: '/system', builder: (_, __) => const SystemScreen()),
        ],
      ),
    ],
  );
});
