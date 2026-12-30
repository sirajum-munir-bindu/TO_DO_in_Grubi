import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../app/theme/app_theme.dart';
import '../../core/errors/api_exception.dart';
import '../../core/repositories/etpm_repositories.dart';
import '../../core/utils/formatters.dart';
import '../../core/widgets/common_widgets.dart';
import '../../shared/models/api_models.dart';

class AdminDashboardScreen extends ConsumerStatefulWidget {
  const AdminDashboardScreen({super.key});

  @override
  ConsumerState<AdminDashboardScreen> createState() => _AdminDashboardScreenState();
}

class _AdminDashboardScreenState extends ConsumerState<AdminDashboardScreen> {
  AdminDashboardDto? _data;
  bool _loading = true;
  bool _acting = false;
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
    try {
      final res = await ref.read(dashboardRepositoryProvider).admin();
      if (!mounted) return;
      setState(() {
        _data = res;
        _loading = false;
      });
    } catch (e) {
      if (!mounted) return;
      setState(() {
        _error = extractErrorMessage(e, 'Failed to load Admin dashboard.');
        _loading = false;
      });
    }
  }

  Future<void> _approve(ProjectDto p) async {
    setState(() => _acting = true);
    try {
      await ref.read(projectRepositoryProvider).approve(p.id);
      if (!mounted) return;
      showToast(context, 'Approved "${p.name}".');
      await _load();
    } catch (e) {
      if (mounted) showToast(context, extractErrorMessage(e), isError: true);
    } finally {
      if (mounted) setState(() => _acting = false);
    }
  }

  Future<void> _reject(ProjectDto p) async {
    final ctrl = TextEditingController();
    final reason = await showDialog<String?>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: Text('Reject "${p.name}"'),
        content: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 420),
          child: TextField(
            controller: ctrl,
            maxLines: 3,
            decoration: const InputDecoration(
              labelText: 'Rejection Reason (optional)',
              hintText: 'Explain what needs revision...',
            ),
          ),
        ),
        actions: [
          TextButton(onPressed: () => Navigator.of(ctx).pop('__CANCEL__'), child: const Text('Cancel')),
          FilledButton(
            style: FilledButton.styleFrom(backgroundColor: AppColors.danger),
            onPressed: () => Navigator.of(ctx).pop(ctrl.text),
            child: const Text('Reject Project'),
          ),
        ],
      ),
    );
    ctrl.dispose();
    if (reason == '__CANCEL__' || reason == null) return;

    setState(() => _acting = true);
    try {
      await ref.read(projectRepositoryProvider).reject(p.id, reason);
      if (!mounted) return;
      showToast(context, 'Rejected "${p.name}".');
      await _load();
    } catch (e) {
      if (mounted) showToast(context, extractErrorMessage(e), isError: true);
    } finally {
      if (mounted) setState(() => _acting = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        PageHeader(
          title: 'Admin Dashboard',
          subtitle: 'Organizational staffing, project approvals, and project progress',
          actions: [
            OutlinedButton.icon(onPressed: _load, icon: const Icon(Icons.refresh, size: 16), label: const Text('Refresh')),
            OutlinedButton(onPressed: () => context.go('/users'), child: const Text('Manage Employees & PMs')),
            FilledButton(onPressed: () => context.go('/projects'), child: const Text('View Projects')),
          ],
        ),
        if (_loading && _data == null)
          const Padding(padding: EdgeInsets.all(48), child: Center(child: CircularProgressIndicator()))
        else if (_error != null)
          ErrorBanner(message: _error!, onRetry: _load)
        else if (_data != null) ...[
          LayoutBuilder(
            builder: (context, constraints) {
              final cols = constraints.maxWidth >= 1000 ? 5 : constraints.maxWidth >= 650 ? 3 : 2;
              final w = (constraints.maxWidth - (cols - 1) * 14) / cols;
              return Wrap(
                spacing: 14,
                runSpacing: 14,
                children: [
                  SizedBox(
                    width: w,
                    child: StatCard(
                      label: 'Pending Approvals',
                      value: '${_data!.pendingApprovalsCount}',
                      hint: 'Awaiting Admin sign-off',
                      icon: Icons.pending_actions_outlined,
                      accentColor: _data!.pendingApprovalsCount > 0 ? AppColors.warning : AppColors.success,
                    ),
                  ),
                  SizedBox(width: w, child: StatCard(label: 'Employees', value: '${_data!.totalEmployees}', hint: 'Active team members', icon: Icons.group_outlined)),
                  SizedBox(width: w, child: StatCard(label: 'Project Managers', value: '${_data!.totalProjectManagers}', hint: 'Active delivery leads', icon: Icons.badge_outlined)),
                  SizedBox(width: w, child: StatCard(label: 'Total Projects', value: '${_data!.totalProjects}', hint: '${_data!.activeProjects} active', icon: Icons.folder_outlined, accentColor: AppColors.info)),
                  SizedBox(width: w, child: StatCard(label: 'Completed', value: '${_data!.completedProjects}', hint: 'Delivered projects', icon: Icons.check_circle_outline, accentColor: AppColors.success)),
                ],
              );
            },
          ),
          if (_data!.pendingApprovals.isNotEmpty) ...[
            const SizedBox(height: 20),
            Card(
              shape: RoundedRectangleBorder(
                borderRadius: BorderRadius.circular(14),
                side: const BorderSide(color: AppColors.warning, width: 1.5),
              ),
              child: Padding(
                padding: const EdgeInsets.all(20),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text('Projects Waiting for Approval (${_data!.pendingApprovals.length})', style: Theme.of(context).textTheme.titleMedium),
                    const SizedBox(height: 12),
                    SingleChildScrollView(
                      scrollDirection: Axis.horizontal,
                      child: DataTable(
                        columns: const [
                          DataColumn(label: Text('PROJECT')),
                          DataColumn(label: Text('MANAGER')),
                          DataColumn(label: Text('MEMBERS'), numeric: true),
                          DataColumn(label: Text('TASKS'), numeric: true),
                          DataColumn(label: Text('ACTIONS')),
                        ],
                        rows: _data!.pendingApprovals
                            .map(
                              (p) => DataRow(
                                cells: [
                                  DataCell(
                                    Column(
                                      crossAxisAlignment: CrossAxisAlignment.start,
                                      mainAxisAlignment: MainAxisAlignment.center,
                                      children: [
                                        InkWell(
                                          onTap: () => context.go('/projects/${p.id}'),
                                          child: Text(p.name, style: const TextStyle(fontWeight: FontWeight.w600, color: AppColors.brand)),
                                        ),
                                        Text(p.description.isEmpty ? '—' : p.description, style: Theme.of(context).textTheme.bodySmall),
                                      ],
                                    ),
                                  ),
                                  DataCell(Text(p.managerName ?? 'Unassigned')),
                                  DataCell(Text('${p.memberCount}')),
                                  DataCell(Text('${p.taskCounts.total}')),
                                  DataCell(
                                    Row(
                                      mainAxisSize: MainAxisSize.min,
                                      children: [
                                        FilledButton(onPressed: _acting ? null : () => _approve(p), child: const Text('Approve')),
                                        const SizedBox(width: 6),
                                        OutlinedButton(
                                          style: OutlinedButton.styleFrom(foregroundColor: AppColors.danger),
                                          onPressed: _acting ? null : () => _reject(p),
                                          child: const Text('Reject'),
                                        ),
                                        const SizedBox(width: 6),
                                        OutlinedButton(onPressed: () => context.go('/projects/${p.id}'), child: const Text('Review')),
                                      ],
                                    ),
                                  ),
                                ],
                              ),
                            )
                            .toList(),
                      ),
                    ),
                  ],
                ),
              ),
            ),
          ],
          const SizedBox(height: 20),
          Card(
            child: Padding(
              padding: const EdgeInsets.all(20),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text('Recent Portfolio Projects', style: Theme.of(context).textTheme.titleMedium),
                  const SizedBox(height: 12),
                  if (_data!.projects.isEmpty)
                    const EmptyState(title: 'No projects yet', subtitle: 'Projects created in the organization will appear here.')
                  else
                    SingleChildScrollView(
                      scrollDirection: Axis.horizontal,
                      child: DataTable(
                        columns: const [
                          DataColumn(label: Text('PROJECT')),
                          DataColumn(label: Text('MANAGER')),
                          DataColumn(label: Text('APPROVAL')),
                          DataColumn(label: Text('STATUS')),
                          DataColumn(label: Text('PROGRESS')),
                          DataColumn(label: Text('ACTIONS')),
                        ],
                        rows: _data!.projects
                            .map(
                              (p) => DataRow(
                                cells: [
                                  DataCell(Text(p.name, style: const TextStyle(fontWeight: FontWeight.w600))),
                                  DataCell(Text(p.managerName ?? 'Unassigned')),
                                  DataCell(StatusBadge(label: Formatters.formatApproval(p.approvalStatus), tone: approvalTone(p.approvalStatus))),
                                  DataCell(StatusBadge(label: p.status, tone: BadgeTone.info)),
                                  DataCell(
                                    SizedBox(
                                      width: 120,
                                      child: Row(
                                        children: [
                                          Expanded(child: ProgressBar(percent: p.progressPercent)),
                                          const SizedBox(width: 6),
                                          Text('${p.progressPercent}%', style: const TextStyle(fontSize: 12)),
                                        ],
                                      ),
                                    ),
                                  ),
                                  DataCell(
                                    OutlinedButton(onPressed: () => context.go('/projects/${p.id}'), child: const Text('Open')),
                                  ),
                                ],
                              ),
                            )
                            .toList(),
                      ),
                    ),
                ],
              ),
            ),
          ),
        ],
      ],
    );
  }
}
