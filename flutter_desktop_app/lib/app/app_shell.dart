import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../core/config/app_config.dart';
import '../core/providers.dart';
import '../core/utils/formatters.dart';
import '../core/widgets/common_widgets.dart';
import '../features/authentication/auth_controller.dart';
import 'theme/app_theme.dart';

class _NavItem {
  final String label;
  final String route;
  final IconData icon;
  final bool visible;

  const _NavItem({
    required this.label,
    required this.route,
    required this.icon,
    required this.visible,
  });
}

class AppShell extends ConsumerWidget {
  final Widget child;
  final String currentLocation;

  const AppShell({super.key, required this.child, required this.currentLocation});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final user = ref.watch(authControllerProvider).user;
    final themeMode = ref.watch(themeModeProvider);
    final isDark = Theme.of(context).brightness == Brightness.dark;
    final width = MediaQuery.sizeOf(context).width;
    final compact = width < 960;

    final isSuper = user?.isSuperAdmin ?? false;
    final isAdmin = user?.isAdmin ?? false;
    final isMgr = user?.isProjectManager ?? false;
    final isEmp = user?.isEmployee ?? false;

    final navItems = <_NavItem>[
      _NavItem(label: 'Super Admin', route: '/dashboard/super-admin', icon: Icons.shield_outlined, visible: isSuper),
      _NavItem(label: 'Admin Overview', route: '/dashboard/admin', icon: Icons.dashboard_outlined, visible: isSuper || isAdmin),
      _NavItem(label: 'Manager Desk', route: '/dashboard/manager', icon: Icons.work_outline, visible: isSuper || isMgr),
      _NavItem(
        label: 'My Workspace',
        route: '/dashboard/employee',
        icon: Icons.space_dashboard_outlined,
        visible: isEmp || (!isSuper && !isAdmin && !isMgr),
      ),
      const _NavItem(label: 'Projects', route: '/projects', icon: Icons.folder_outlined, visible: true),
      _NavItem(
        label: 'Users',
        route: '/users',
        icon: Icons.people_outline,
        visible: user?.hasPermission('users:read_all') ?? false,
      ),
      _NavItem(label: 'Roles & Access', route: '/roles', icon: Icons.admin_panel_settings_outlined, visible: isSuper),
      _NavItem(label: 'Audit & Settings', route: '/system', icon: Icons.tune_outlined, visible: isSuper),
    ].where((i) => i.visible).toList();

    final sidebar = _SidebarContent(
      items: navItems,
      currentLocation: currentLocation,
      userName: user?.fullName ?? 'User',
      userRole: user != null && user.roles.isNotEmpty ? Formatters.formatRole(user.roles.first) : 'User',
      isDark: isDark,
      onNavigate: (route) {
        if (compact) Navigator.of(context).maybePop();
        context.go(route);
      },
      onLogout: () async {
        await ref.read(authControllerProvider.notifier).logout();
        if (context.mounted) context.go('/login');
      },
    );

    return Scaffold(
      drawer: compact ? Drawer(width: 256, child: sidebar) : null,
      body: Row(
        children: [
          if (!compact) SizedBox(width: 256, child: sidebar),
          Expanded(
            child: Column(
              children: [
                Container(
                  height: 58,
                  padding: const EdgeInsets.symmetric(horizontal: 20),
                  decoration: BoxDecoration(
                    color: Theme.of(context).colorScheme.surface,
                    border: Border(
                      bottom: BorderSide(
                        color: isDark ? AppColors.darkBorder : AppColors.lightBorder,
                      ),
                    ),
                  ),
                  child: Row(
                    children: [
                      if (compact)
                        Builder(
                          builder: (ctx) => IconButton(
                            icon: const Icon(Icons.menu),
                            onPressed: () => Scaffold.of(ctx).openDrawer(),
                          ),
                        ),
                      const Spacer(),
                      if (user != null) ...[
                        StatusBadge(
                          label: Formatters.formatRole(user.roles.isNotEmpty ? user.roles.first : 'USER'),
                          tone: BadgeTone.brand,
                        ),
                        const SizedBox(width: 12),
                        if (width >= 720)
                          Text(user.email, style: Theme.of(context).textTheme.bodySmall),
                        const SizedBox(width: 10),
                      ],
                      Tooltip(
                        message: themeMode == ThemeMode.dark ? 'Switch to Light Mode (Ctrl+Shift+T)' : 'Switch to Dark Mode (Ctrl+Shift+T)',
                        child: IconButton(
                          icon: Icon(themeMode == ThemeMode.dark ? Icons.light_mode_outlined : Icons.dark_mode_outlined, size: 19),
                          onPressed: () => ref.read(themeModeProvider.notifier).toggle(),
                        ),
                      ),
                    ],
                  ),
                ),
                Expanded(
                  child: SelectionArea(
                    child: SingleChildScrollView(
                      padding: const EdgeInsets.all(24),
                      child: Center(
                        child: ConstrainedBox(
                          constraints: const BoxConstraints(maxWidth: 1400),
                          child: child,
                        ),
                      ),
                    ),
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

class _SidebarContent extends StatelessWidget {
  final List<_NavItem> items;
  final String currentLocation;
  final String userName;
  final String userRole;
  final bool isDark;
  final ValueChanged<String> onNavigate;
  final VoidCallback onLogout;

  const _SidebarContent({
    required this.items,
    required this.currentLocation,
    required this.userName,
    required this.userRole,
    required this.isDark,
    required this.onNavigate,
    required this.onLogout,
  });

  @override
  Widget build(BuildContext context) {
    final bg = isDark ? AppColors.darkSidebar : AppColors.lightSidebar;
    final hover = isDark ? AppColors.darkSidebarHover : AppColors.lightSidebarHover;

    return Container(
      color: bg,
      padding: const EdgeInsets.fromLTRB(14, 18, 14, 16),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Padding(
            padding: const EdgeInsets.fromLTRB(6, 4, 6, 18),
            child: Row(
              children: [
                Container(
                  width: 36,
                  height: 36,
                  decoration: BoxDecoration(
                    color: AppColors.brand,
                    borderRadius: BorderRadius.circular(9),
                  ),
                  alignment: Alignment.center,
                  child: const Text(
                    'ET',
                    style: TextStyle(color: Colors.white, fontWeight: FontWeight.w700, fontSize: 13),
                  ),
                ),
                const SizedBox(width: 11),
                const Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(AppConfig.appName, style: TextStyle(color: Colors.white, fontWeight: FontWeight.w700, fontSize: 15)),
                      Text(AppConfig.appSubtitle, style: TextStyle(color: Color(0xFF94A3B8), fontSize: 11)),
                    ],
                  ),
                ),
              ],
            ),
          ),
          Divider(color: Colors.white.withValues(alpha: 0.08), height: 1),
          const SizedBox(height: 14),
          Expanded(
            child: ListView.separated(
              itemCount: items.length,
              separatorBuilder: (_, __) => const SizedBox(height: 4),
              itemBuilder: (context, index) {
                final item = items[index];
                final active = currentLocation == item.route ||
                    (item.route == '/projects' && currentLocation.startsWith('/projects'));
                return Material(
                  color: active ? AppColors.brand : Colors.transparent,
                  borderRadius: BorderRadius.circular(8),
                  child: InkWell(
                    borderRadius: BorderRadius.circular(8),
                    hoverColor: active ? AppColors.brand : hover,
                    onTap: () => onNavigate(item.route),
                    child: Padding(
                      padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
                      child: Row(
                        children: [
                          Icon(item.icon, size: 18, color: active ? Colors.white : const Color(0xFFCBD5E1)),
                          const SizedBox(width: 10),
                          Expanded(
                            child: Text(
                              item.label,
                              style: TextStyle(
                                color: active ? Colors.white : const Color(0xFFCBD5E1),
                                fontWeight: active ? FontWeight.w600 : FontWeight.w500,
                                fontSize: 13.5,
                              ),
                            ),
                          ),
                        ],
                      ),
                    ),
                  ),
                );
              },
            ),
          ),
          Divider(color: Colors.white.withValues(alpha: 0.08), height: 1),
          const SizedBox(height: 12),
          Row(
            children: [
              CircleAvatar(
                radius: 17,
                backgroundColor: const Color(0xFF334155),
                child: Text(
                  Formatters.initials(userName),
                  style: const TextStyle(color: Colors.white, fontSize: 12, fontWeight: FontWeight.w700),
                ),
              ),
              const SizedBox(width: 10),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      userName,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: const TextStyle(color: Colors.white, fontSize: 13, fontWeight: FontWeight.w600),
                    ),
                    Text(userRole, style: const TextStyle(color: Color(0xFF94A3B8), fontSize: 11)),
                  ],
                ),
              ),
            ],
          ),
          const SizedBox(height: 12),
          OutlinedButton.icon(
            style: OutlinedButton.styleFrom(
              foregroundColor: const Color(0xFFE2E8F0),
              side: BorderSide(color: Colors.white.withValues(alpha: 0.16)),
              padding: const EdgeInsets.symmetric(vertical: 10),
            ),
            onPressed: onLogout,
            icon: const Icon(Icons.logout, size: 16),
            label: const Text('Sign out'),
          ),
        ],
      ),
    );
  }
}
