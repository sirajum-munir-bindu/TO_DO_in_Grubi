import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../app/theme/app_theme.dart';
import '../../core/errors/api_exception.dart';
import '../../core/repositories/etpm_repositories.dart';
import '../../core/utils/formatters.dart';
import '../../core/widgets/common_widgets.dart';
import '../../shared/models/api_models.dart';

class EmployeeDashboardScreen extends ConsumerStatefulWidget {
  const EmployeeDashboardScreen({super.key});

  @override
  ConsumerState<EmployeeDashboardScreen> createState() => _EmployeeDashboardScreenState();
}

class _EmployeeDashboardScreenState extends ConsumerState<EmployeeDashboardScreen> {
  EmployeeDashboardDto? _data;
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
    try {
      final res = await ref.read(dashboardRepositoryProvider).employee();
      if (!mounted) return;
      setState(() {
        _data = res;
        _loading = false;
      });
    } catch (e) {
      if (!mounted) return;
      setState(() {
        _error = extractErrorMessage(e, 'Failed to load your workspace.');
        _loading = false;
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        PageHeader(
          title: 'My Workspace',
          subtitle: 'Your assigned projects, task counts, and upcoming deadlines',
          actions: [
            OutlinedButton.icon(onPressed: _load, icon: const Icon(Icons.refresh, size: 16), label: const Text('Refresh')),
            FilledButton(onPressed: () => context.go('/projects'), child: const Text('All My Projects')),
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
                  SizedBox(width: w, child: StatCard(label: 'My Projects', value: '${_data!.myProjectsCount}', hint: '${_data!.assignedTasksCount} total assigned tasks', icon: Icons.folder_outlined)),
                  SizedBox(
                    width: w,
                    child: StatCard(
                      label: 'Pending Work',
                      value: '${_data!.pendingCount}',
                      hint: _data!.pendingCount > 0 ? '${_data!.todoCount} to do · ${_data!.doingCount} in progress' : 'All assigned work completed',
                      trailing: StatusBadge(
                        label: _data!.pendingCount > 0 ? 'Pending' : 'All Clear',
                        tone: _data!.pendingCount > 0 ? BadgeTone.warning : BadgeTone.success,
                      ),
                    ),
                  ),
                  SizedBox(width: w, child: StatCard(label: 'To Do', value: '${_data!.todoCount}', hint: 'Not started yet', icon: Icons.radio_button_unchecked, accentColor: AppColors.info)),
                  SizedBox(width: w, child: StatCard(label: 'Doing', value: '${_data!.doingCount}', hint: 'Currently in progress', icon: Icons.timelapse, accentColor: AppColors.warning)),
                  SizedBox(width: w, child: StatCard(label: 'Done', value: '${_data!.doneCount}', hint: 'Completed tasks', icon: Icons.check_circle_outline, accentColor: AppColors.success)),
                ],
              );
            },
          ),
          const SizedBox(height: 20),
          LayoutBuilder(
            builder: (context, constraints) {
              final sideBySide = constraints.maxWidth >= 900;
              final projCard = Card(
                child: Padding(
                  padding: const EdgeInsets.all(20),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text('Assigned Projects', style: Theme.of(context).textTheme.titleMedium),
                      const SizedBox(height: 12),
                      if (_data!.projects.isEmpty)
                        const EmptyState(
                          title: 'No projects assigned yet',
                          subtitle: 'When a Project Manager adds you to an approved project, it will appear here.',
                        )
                      else
                        ListView.separated(
                          shrinkWrap: true,
                          physics: const NeverScrollableScrollPhysics(),
                          itemCount: _data!.projects.length,
                          separatorBuilder: (_, __) => const Divider(height: 16),
                          itemBuilder: (_, idx) {
                            final p = _data!.projects[idx];
                            return Row(
                              children: [
                                Expanded(
                                  child: Column(
                                    crossAxisAlignment: CrossAxisAlignment.start,
                                    children: [
                                      Text(p.name, style: const TextStyle(fontWeight: FontWeight.w600)),
                                      const SizedBox(height: 2),
                                      Text(
                                        '${p.taskCounts.doing > 0 ? '1 task active (DOING)' : 'Ready to start a task'} · ${p.progressPercent}% done',
                                        style: Theme.of(context).textTheme.bodySmall,
                                      ),
                                    ],
                                  ),
                                ),
                                FilledButton(onPressed: () => context.go('/projects/${p.id}/kanban'), child: const Text('Open Board')),
                              ],
                            );
                          },
                        ),
                    ],
                  ),
                ),
              );

              final deadlineCard = Card(
                child: Padding(
                  padding: const EdgeInsets.all(20),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text('Upcoming Deadlines', style: Theme.of(context).textTheme.titleMedium),
                      const SizedBox(height: 12),
                      if (_data!.upcomingDeadlines.isEmpty)
                        const EmptyState(
                          icon: Icons.event_available_outlined,
                          title: 'No upcoming deadlines',
                          subtitle: 'You have no pending tasks with upcoming due dates.',
                        )
                      else
                        ListView.separated(
                          shrinkWrap: true,
                          physics: const NeverScrollableScrollPhysics(),
                          itemCount: _data!.upcomingDeadlines.length,
                          separatorBuilder: (_, __) => const Divider(height: 16),
                          itemBuilder: (_, idx) {
                            final t = _data!.upcomingDeadlines[idx];
                            return Row(
                              children: [
                                StatusBadge(label: t.priority, tone: priorityTone(t.priority)),
                                const SizedBox(width: 10),
                                Expanded(
                                  child: Column(
                                    crossAxisAlignment: CrossAxisAlignment.start,
                                    children: [
                                      Text(t.title, style: const TextStyle(fontWeight: FontWeight.w600)),
                                      Text(t.projectName, style: Theme.of(context).textTheme.bodySmall),
                                    ],
                                  ),
                                ),
                                Text(Formatters.formatDate(t.dueDate, includeYear: false), style: Theme.of(context).textTheme.bodySmall),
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
                    Expanded(child: projCard),
                    const SizedBox(width: 16),
                    Expanded(child: deadlineCard),
                  ],
                );
              }
              return Column(children: [projCard, const SizedBox(height: 16), deadlineCard]);
            },
          ),
          const SizedBox(height: 16),
          Card(
            child: Padding(
              padding: const EdgeInsets.all(20),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text('Recently Updated Tasks', style: Theme.of(context).textTheme.titleMedium),
                  const SizedBox(height: 12),
                  if (_data!.recentlyUpdated.isEmpty)
                    const EmptyState(
                      icon: Icons.update,
                      title: 'No recent task updates',
                      subtitle: 'Tasks assigned to you will appear here as they are updated.',
                    )
                  else
                    SingleChildScrollView(
                      scrollDirection: Axis.horizontal,
                      child: DataTable(
                        headingRowHeight: 40,
                        columns: const [
                          DataColumn(label: Text('TASK')),
                          DataColumn(label: Text('PROJECT')),
                          DataColumn(label: Text('PRIORITY')),
                          DataColumn(label: Text('STATUS')),
                          DataColumn(label: Text('UPDATED')),
                          DataColumn(label: Text('ACTION')),
                        ],
                        rows: _data!.recentlyUpdated
                            .map(
                              (t) => DataRow(
                                cells: [
                                  DataCell(Text(t.title, style: const TextStyle(fontWeight: FontWeight.w600))),
                                  DataCell(Text(t.projectName)),
                                  DataCell(StatusBadge(label: t.priority, tone: priorityTone(t.priority))),
                                  DataCell(
                                    StatusBadge(
                                      label: t.status,
                                      tone: t.status == 'DONE' ? BadgeTone.success : t.status == 'DOING' ? BadgeTone.warning : BadgeTone.neutral,
                                    ),
                                  ),
                                  DataCell(Text(Formatters.formatDateTime(t.updatedAt), style: const TextStyle(fontSize: 12))),
                                  DataCell(
                                    OutlinedButton(onPressed: () => context.go('/projects/${t.projectId}/kanban'), child: const Text('Board')),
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
