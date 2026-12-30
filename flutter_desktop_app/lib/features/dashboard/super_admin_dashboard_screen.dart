import 'package:fl_chart/fl_chart.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../app/theme/app_theme.dart';
import '../../core/errors/api_exception.dart';
import '../../core/repositories/etpm_repositories.dart';
import '../../core/utils/formatters.dart';
import '../../core/widgets/common_widgets.dart';
import '../../shared/models/api_models.dart';

class SuperAdminDashboardScreen extends ConsumerStatefulWidget {
  const SuperAdminDashboardScreen({super.key});

  @override
  ConsumerState<SuperAdminDashboardScreen> createState() => _SuperAdminDashboardScreenState();
}

class _SuperAdminDashboardScreenState extends ConsumerState<SuperAdminDashboardScreen> {
  SuperAdminDashboardDto? _data;
  HealthStatusDto? _health;
  bool _loading = true;
  String? _error;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() {
      _loading = true;
      _error = null;
    });
    final repo = ref.read(dashboardRepositoryProvider);
    try {
      final results = await Future.wait([
        repo.superAdmin(),
        repo.healthReady().catchError((_) => const HealthStatusDto(status: 'DOWN', postgresql: 'DOWN', valkey: 'UNKNOWN')),
      ]);
      if (!mounted) return;
      setState(() {
        _data = results[0] as SuperAdminDashboardDto;
        _health = results[1] as HealthStatusDto;
        _loading = false;
      });
    } catch (e) {
      if (!mounted) return;
      setState(() {
        _error = extractErrorMessage(e, 'Unable to load dashboard metrics.');
        _loading = false;
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    final isDark = Theme.of(context).brightness == Brightness.dark;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        // Hero Header
        Container(
          padding: const EdgeInsets.all(24),
          margin: const EdgeInsets.only(bottom: 20),
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(16),
            gradient: LinearGradient(
              colors: isDark
                  ? [const Color(0xFF1E1B4B), const Color(0xFF0F172A)]
                  : [const Color(0xFF0F172A), const Color(0xFF312E81)],
              begin: Alignment.topLeft,
              end: Alignment.bottomRight,
            ),
          ),
          child: Wrap(
            alignment: WrapAlignment.spaceBetween,
            crossAxisAlignment: WrapCrossAlignment.center,
            runSpacing: 16,
            spacing: 16,
            children: [
              Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      Container(
                        width: 8,
                        height: 8,
                        decoration: BoxDecoration(
                          shape: BoxShape.circle,
                          color: _health?.isUp == true ? const Color(0xFF34D399) : const Color(0xFFFBBF24),
                        ),
                      ),
                      const SizedBox(width: 8),
                      Text(
                        _health == null
                            ? 'Checking system health...'
                            : _health!.isUp
                                ? 'All core systems operational · PG ${_health!.postgresql} · Valkey ${_health!.valkey}'
                                : 'Attention required · PG ${_health!.postgresql}',
                        style: const TextStyle(color: Color(0xFFE2E8F0), fontSize: 12, fontWeight: FontWeight.w500),
                      ),
                    ],
                  ),
                  const SizedBox(height: 10),
                  const Text(
                    'Super Admin Control Panel',
                    style: TextStyle(color: Colors.white, fontSize: 24, fontWeight: FontWeight.w700, letterSpacing: -0.4),
                  ),
                  const SizedBox(height: 4),
                  const Text(
                    'Centralized command center for users, RBAC security, project governance, and audit telemetry.',
                    style: TextStyle(color: Color(0xFFCBD5E1), fontSize: 13),
                  ),
                ],
              ),
              Wrap(
                spacing: 8,
                runSpacing: 8,
                children: [
                  OutlinedButton.icon(
                    style: OutlinedButton.styleFrom(
                      foregroundColor: Colors.white,
                      side: BorderSide(color: Colors.white.withValues(alpha: 0.28)),
                    ),
                    onPressed: _loading ? null : _load,
                    icon: const Icon(Icons.refresh, size: 16),
                    label: const Text('Refresh'),
                  ),
                  OutlinedButton(
                    style: OutlinedButton.styleFrom(
                      foregroundColor: Colors.white,
                      side: BorderSide(color: Colors.white.withValues(alpha: 0.28)),
                    ),
                    onPressed: () => context.go('/users'),
                    child: const Text('Users'),
                  ),
                  OutlinedButton(
                    style: OutlinedButton.styleFrom(
                      foregroundColor: Colors.white,
                      side: BorderSide(color: Colors.white.withValues(alpha: 0.28)),
                    ),
                    onPressed: () => context.go('/roles'),
                    child: const Text('Roles'),
                  ),
                  FilledButton(
                    onPressed: () => context.go('/system'),
                    child: const Text('Audit & Settings'),
                  ),
                ],
              ),
            ],
          ),
        ),
        if (_loading && _data == null)
          const Padding(
            padding: EdgeInsets.all(48),
            child: Center(child: CircularProgressIndicator()),
          )
        else if (_error != null)
          ErrorBanner(message: _error!, onRetry: _load)
        else if (_data != null) ...[
          LayoutBuilder(
            builder: (context, constraints) {
              final cols = constraints.maxWidth >= 1000 ? 4 : constraints.maxWidth >= 600 ? 2 : 1;
              final itemWidth = (constraints.maxWidth - (cols - 1) * 16) / cols;
              return Wrap(
                spacing: 16,
                runSpacing: 16,
                children: [
                  SizedBox(
                    width: itemWidth,
                    child: StatCard(
                      label: 'Active Users',
                      value: '${_data!.totalUsers}',
                      hint: '${_data!.totalAdmins} Admin · ${_data!.totalProjectManagers} PM · ${_data!.totalEmployees} Emp',
                      icon: Icons.people_outline,
                      accentColor: AppColors.brand,
                    ),
                  ),
                  SizedBox(
                    width: itemWidth,
                    child: StatCard(
                      label: 'Project Portfolio',
                      value: '${_data!.totalProjects}',
                      hint: '${_data!.activeProjects} active · ${_data!.planningProjects} planning · ${_data!.completedProjects} done',
                      icon: Icons.folder_outlined,
                      accentColor: AppColors.info,
                    ),
                  ),
                  SizedBox(
                    width: itemWidth,
                    child: StatCard(
                      label: 'Pending Approvals',
                      value: '${_data!.pendingApprovalsCount}',
                      hint: _data!.pendingApprovalsCount > 0 ? 'Projects awaiting review' : 'Approval queue is clear',
                      icon: Icons.pending_actions_outlined,
                      accentColor: _data!.pendingApprovalsCount > 0 ? AppColors.warning : AppColors.success,
                    ),
                  ),
                  SizedBox(
                    width: itemWidth,
                    child: StatCard(
                      label: 'Total Tasks',
                      value: '${_data!.taskCounts.total}',
                      hint: '${_data!.taskCounts.todo} To Do · ${_data!.taskCounts.doing} Doing · ${_data!.taskCounts.done} Done',
                      icon: Icons.task_alt_outlined,
                      accentColor: AppColors.success,
                    ),
                  ),
                ],
              );
            },
          ),
          const SizedBox(height: 20),
          LayoutBuilder(
            builder: (context, constraints) {
              final sideBySide = constraints.maxWidth >= 900;
              final chartCard = Card(
                child: Padding(
                  padding: const EdgeInsets.all(20),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text('Global Task Distribution', style: Theme.of(context).textTheme.titleMedium),
                      const SizedBox(height: 4),
                      Text('Live count across all projects', style: Theme.of(context).textTheme.bodySmall),
                      const SizedBox(height: 20),
                      SizedBox(
                        height: 220,
                        child: _data!.taskCounts.total == 0
                            ? const Center(child: Text('No tasks recorded yet.'))
                            : PieChart(
                                PieChartData(
                                  sectionsSpace: 3,
                                  centerSpaceRadius: 48,
                                  sections: [
                                    PieChartSectionData(
                                      value: _data!.taskCounts.todo.toDouble(),
                                      color: AppColors.info,
                                      title: '${_data!.taskCounts.todo}',
                                      radius: 46,
                                      titleStyle: const TextStyle(color: Colors.white, fontWeight: FontWeight.w700, fontSize: 13),
                                    ),
                                    PieChartSectionData(
                                      value: _data!.taskCounts.doing.toDouble(),
                                      color: AppColors.warning,
                                      title: '${_data!.taskCounts.doing}',
                                      radius: 46,
                                      titleStyle: const TextStyle(color: Colors.white, fontWeight: FontWeight.w700, fontSize: 13),
                                    ),
                                    PieChartSectionData(
                                      value: _data!.taskCounts.done.toDouble(),
                                      color: AppColors.success,
                                      title: '${_data!.taskCounts.done}',
                                      radius: 46,
                                      titleStyle: const TextStyle(color: Colors.white, fontWeight: FontWeight.w700, fontSize: 13),
                                    ),
                                  ],
                                ),
                              ),
                      ),
                      const SizedBox(height: 12),
                      Wrap(
                        spacing: 16,
                        children: [
                          _LegendDot(color: AppColors.info, label: 'To Do (${_data!.taskCounts.todo})'),
                          _LegendDot(color: AppColors.warning, label: 'Doing (${_data!.taskCounts.doing})'),
                          _LegendDot(color: AppColors.success, label: 'Done (${_data!.taskCounts.done})'),
                        ],
                      ),
                    ],
                  ),
                ),
              );

              final activityCard = Card(
                child: Padding(
                  padding: const EdgeInsets.all(20),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          Text('Recent Audit Activity', style: Theme.of(context).textTheme.titleMedium),
                          TextButton(onPressed: () => context.go('/system'), child: const Text('View all')),
                        ],
                      ),
                      const SizedBox(height: 8),
                      if (_data!.recentActivity.isEmpty)
                        const EmptyState(
                          icon: Icons.history,
                          title: 'No audit events yet',
                          subtitle: 'System and security actions will appear here.',
                        )
                      else
                        ListView.separated(
                          shrinkWrap: true,
                          physics: const NeverScrollableScrollPhysics(),
                          itemCount: _data!.recentActivity.length,
                          separatorBuilder: (_, __) => const Divider(height: 14),
                          itemBuilder: (_, idx) {
                            final ev = _data!.recentActivity[idx];
                            return Row(
                              children: [
                                StatusBadge(label: ev.action, tone: BadgeTone.info),
                                const SizedBox(width: 10),
                                Expanded(
                                  child: Text(
                                    '${ev.actorEmail ?? 'System'} · ${ev.entityType}',
                                    overflow: TextOverflow.ellipsis,
                                    style: const TextStyle(fontSize: 13),
                                  ),
                                ),
                                const SizedBox(width: 8),
                                Text(Formatters.formatDateTime(ev.createdAt), style: Theme.of(context).textTheme.bodySmall),
                              ],
                            );
                          },
                        ),
                    ],
                  ),
                ),
              );

              if (sideBySide) {
                return Row(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Expanded(flex: 4, child: chartCard),
                    const SizedBox(width: 16),
                    Expanded(flex: 6, child: activityCard),
                  ],
                );
              }
              return Column(children: [chartCard, const SizedBox(height: 16), activityCard]);
            },
          ),
        ],
      ],
    );
  }
}

class _LegendDot extends StatelessWidget {
  final Color color;
  final String label;
  const _LegendDot({required this.color, required this.label});

  @override
  Widget build(BuildContext context) {
    return Row(
      mainAxisSize: MainAxisSize.min,
      children: [
        Container(width: 10, height: 10, decoration: BoxDecoration(color: color, borderRadius: BorderRadius.circular(3))),
        const SizedBox(width: 6),
        Text(label, style: const TextStyle(fontSize: 12.5)),
      ],
    );
  }
}
