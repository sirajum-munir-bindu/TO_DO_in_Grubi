import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../app/theme/app_theme.dart';
import '../../core/errors/api_exception.dart';
import '../../core/repositories/etpm_repositories.dart';
import '../../core/utils/formatters.dart';
import '../../core/widgets/common_widgets.dart';
import '../../shared/models/api_models.dart';

class ManagerDashboardScreen extends ConsumerStatefulWidget {
  const ManagerDashboardScreen({super.key});

  @override
  ConsumerState<ManagerDashboardScreen> createState() => _ManagerDashboardScreenState();
}

class _ManagerDashboardScreenState extends ConsumerState<ManagerDashboardScreen> {
  ManagerDashboardDto? _data;
  ProjectMemberStatsResponse? _selectedStats;
  String? _selectedProjectId;
  bool _loading = true;
  bool _loadingStats = false;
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
      final res = await ref.read(dashboardRepositoryProvider).manager();
      if (!mounted) return;
      setState(() {
        _data = res;
        _loading = false;
      });
      if (res.projects.isNotEmpty) {
        final target = _selectedProjectId ?? res.projects.first.id;
        await _loadStats(target);
      }
    } catch (e) {
      if (!mounted) return;
      setState(() {
        _error = extractErrorMessage(e, 'Failed to load Manager dashboard.');
        _loading = false;
      });
    }
  }

  Future<void> _loadStats(String projectId) async {
    setState(() {
      _selectedProjectId = projectId;
      _loadingStats = true;
    });
    try {
      final stats = await ref.read(projectRepositoryProvider).getMemberStats(projectId);
      if (!mounted) return;
      setState(() {
        _selectedStats = stats;
        _loadingStats = false;
      });
    } catch (e) {
      if (!mounted) return;
      setState(() => _loadingStats = false);
      showToast(context, extractErrorMessage(e), isError: true);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        PageHeader(
          title: 'Project Manager Dashboard',
          subtitle: 'Track your assigned projects, team member statistics, and active task flow',
          actions: [
            OutlinedButton.icon(onPressed: _load, icon: const Icon(Icons.refresh, size: 16), label: const Text('Refresh')),
            FilledButton(onPressed: () => context.go('/projects'), child: const Text('Manage My Projects')),
          ],
        ),
        if (_loading && _data == null)
          const Padding(padding: EdgeInsets.all(48), child: Center(child: CircularProgressIndicator()))
        else if (_error != null)
          ErrorBanner(message: _error!, onRetry: _load)
        else if (_data != null) ...[
          LayoutBuilder(
            builder: (context, constraints) {
              final cols = constraints.maxWidth >= 900 ? 4 : 2;
              final w = (constraints.maxWidth - (cols - 1) * 16) / cols;
              return Wrap(
                spacing: 16,
                runSpacing: 16,
                children: [
                  SizedBox(width: w, child: StatCard(label: 'My Projects', value: '${_data!.myProjectsCount}', hint: '${_data!.totalMembers} total member seats', icon: Icons.folder_outlined)),
                  SizedBox(width: w, child: StatCard(label: 'Pending (To Do)', value: '${_data!.todoTasks}', hint: 'Out of ${_data!.totalTasks} total tasks', icon: Icons.assignment_outlined, accentColor: AppColors.info)),
                  SizedBox(width: w, child: StatCard(label: 'Active (Doing)', value: '${_data!.doingTasks}', hint: 'Max 1 active task per project', icon: Icons.play_circle_outline, accentColor: AppColors.warning)),
                  SizedBox(width: w, child: StatCard(label: 'Completed (Done)', value: '${_data!.doneTasks}', hint: 'Across your projects', icon: Icons.check_circle_outline, accentColor: AppColors.success)),
                ],
              );
            },
          ),
          const SizedBox(height: 20),
          Card(
            child: Padding(
              padding: const EdgeInsets.all(20),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text('My Projects', style: Theme.of(context).textTheme.titleMedium),
                  const SizedBox(height: 14),
                  if (_data!.projects.isEmpty)
                    const EmptyState(
                      title: 'No projects assigned yet',
                      subtitle: 'Create a new project from the Projects page to start organizing your team.',
                    )
                  else
                    LayoutBuilder(
                      builder: (context, constraints) {
                        final cols = constraints.maxWidth >= 900 ? 2 : 1;
                        final w = (constraints.maxWidth - (cols - 1) * 14) / cols;
                        return Wrap(
                          spacing: 14,
                          runSpacing: 14,
                          children: _data!.projects.map((p) {
                            final selected = p.id == _selectedProjectId;
                            return SizedBox(
                              width: w,
                              child: Container(
                                padding: const EdgeInsets.all(16),
                                decoration: BoxDecoration(
                                  borderRadius: BorderRadius.circular(12),
                                  border: Border.all(
                                    color: selected ? AppColors.brand : Theme.of(context).dividerColor,
                                    width: selected ? 1.6 : 1,
                                  ),
                                ),
                                child: Column(
                                  crossAxisAlignment: CrossAxisAlignment.start,
                                  children: [
                                    Row(
                                      children: [
                                        Expanded(child: Text(p.name, style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 15))),
                                        StatusBadge(label: Formatters.formatApproval(p.approvalStatus), tone: approvalTone(p.approvalStatus)),
                                        const SizedBox(width: 6),
                                        StatusBadge(label: p.status, tone: BadgeTone.info),
                                      ],
                                    ),
                                    if (p.approvalStatus == 'PENDING_APPROVAL')
                                      const Padding(
                                        padding: EdgeInsets.only(top: 6),
                                        child: Text(
                                          'Waiting for Admin approval — hidden from members until approved.',
                                          style: TextStyle(fontSize: 11.5, color: AppColors.warning),
                                        ),
                                      ),
                                    const SizedBox(height: 6),
                                    Text(
                                      p.description.isEmpty ? 'No description' : p.description,
                                      style: Theme.of(context).textTheme.bodySmall,
                                      maxLines: 2,
                                      overflow: TextOverflow.ellipsis,
                                    ),
                                    const SizedBox(height: 12),
                                    ProgressBar(percent: p.progressPercent),
                                    const SizedBox(height: 10),
                                    Wrap(
                                      alignment: WrapAlignment.spaceBetween,
                                      crossAxisAlignment: WrapCrossAlignment.center,
                                      spacing: 8,
                                      runSpacing: 8,
                                      children: [
                                        Text(
                                          '${p.memberCount} members · ${p.taskCounts.done}/${p.taskCounts.total} done',
                                          style: Theme.of(context).textTheme.bodySmall,
                                        ),
                                        Wrap(
                                          spacing: 6,
                                          children: [
                                            OutlinedButton(onPressed: () => _loadStats(p.id), child: const Text('Team Stats')),
                                            OutlinedButton(onPressed: () => context.go('/projects/${p.id}'), child: const Text('Details')),
                                            FilledButton(onPressed: () => context.go('/projects/${p.id}/kanban'), child: const Text('Kanban')),
                                          ],
                                        ),
                                      ],
                                    ),
                                  ],
                                ),
                              ),
                            );
                          }).toList(),
                        );
                      },
                    ),
                ],
              ),
            ),
          ),
          if (_selectedProjectId != null) ...[
            const SizedBox(height: 20),
            Card(
              child: Padding(
                padding: const EdgeInsets.all(20),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        Text(
                          _selectedStats != null ? 'Team Member Stats — ${_selectedStats!.projectName}' : 'Team Member Stats',
                          style: Theme.of(context).textTheme.titleMedium,
                        ),
                        if (_selectedStats != null && _selectedStats!.unassignedTasks > 0)
                          StatusBadge(label: '${_selectedStats!.unassignedTasks} unassigned tasks', tone: BadgeTone.warning),
                      ],
                    ),
                    const SizedBox(height: 12),
                    if (_loadingStats)
                      const Padding(padding: EdgeInsets.all(24), child: Center(child: CircularProgressIndicator()))
                    else if (_selectedStats != null)
                      MemberStatsTable(stats: _selectedStats!),
                  ],
                ),
              ),
            ),
          ],
        ],
      ],
    );
  }
}
