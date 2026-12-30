import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../app/theme/app_theme.dart';
import '../../core/errors/api_exception.dart';
import '../../core/repositories/etpm_repositories.dart';
import '../../core/utils/formatters.dart';
import '../../core/widgets/common_widgets.dart';
import '../../features/authentication/auth_controller.dart';
import '../../shared/models/api_models.dart';

class KanbanBoardScreen extends ConsumerStatefulWidget {
  final String projectId;
  const KanbanBoardScreen({super.key, required this.projectId});

  @override
  ConsumerState<KanbanBoardScreen> createState() => _KanbanBoardScreenState();
}

class _KanbanBoardScreenState extends ConsumerState<KanbanBoardScreen> {
  ProjectDto? _project;
  List<TaskDto> _tasks = [];
  bool _loading = true;
  bool _syncing = false;
  String? _error;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() {
      if (_tasks.isEmpty) _loading = true;
      _syncing = true;
      _error = null;
    });
    try {
      final results = await Future.wait([
        ref.read(projectRepositoryProvider).getById(widget.projectId),
        ref.read(taskRepositoryProvider).listByProject(widget.projectId),
      ]);
      if (!mounted) return;
      setState(() {
        _project = results[0] as ProjectDto;
        _tasks = results[1] as List<TaskDto>;
        _loading = false;
        _syncing = false;
      });
    } catch (e) {
      if (!mounted) return;
      setState(() {
        _error = extractErrorMessage(e);
        _loading = false;
        _syncing = false;
      });
    }
  }

  bool _canMove(TaskDto t) {
    final user = ref.read(authControllerProvider).user;
    if (user == null) return false;
    if (user.isSuperAdmin || _project?.managerId == user.id) return true;
    return t.assigneeId == user.id;
  }

  Future<void> _moveTask(TaskDto task, String targetStatus) async {
    if (task.status == targetStatus || _syncing) return;
    setState(() => _syncing = true);
    try {
      await ref.read(taskRepositoryProvider).updateStatus(
            task.id,
            status: targetStatus,
            version: task.version,
          );
      if (!mounted) return;
      showToast(context, 'Moved "${task.title}" to $targetStatus.');
      await _load();
    } catch (e) {
      if (!mounted) return;
      setState(() => _syncing = false);
      showToast(context, extractErrorMessage(e), isError: true);
      await _load();
    }
  }

  Future<void> _openHistory(TaskDto task) async {
    showDialog<void>(
      context: context,
      builder: (ctx) => FutureBuilder<List<TaskHistoryDto>>(
        future: ref.read(taskRepositoryProvider).history(task.id),
        builder: (ctx, snap) {
          return AlertDialog(
            title: Text('History — ${task.title}'),
            content: SizedBox(
              width: 480,
              child: snap.connectionState == ConnectionState.waiting
                  ? const SizedBox(height: 120, child: Center(child: CircularProgressIndicator()))
                  : snap.hasError
                      ? Text(extractErrorMessage(snap.error!), style: const TextStyle(color: AppColors.danger))
                      : (snap.data ?? const []).isEmpty
                          ? const Text('No history entries recorded yet.')
                          : ConstrainedBox(
                              constraints: const BoxConstraints(maxHeight: 380),
                              child: ListView.separated(
                                shrinkWrap: true,
                                itemCount: snap.data!.length,
                                separatorBuilder: (_, __) => const Divider(height: 14),
                                itemBuilder: (_, idx) {
                                  final h = snap.data![idx];
                                  return Column(
                                    crossAxisAlignment: CrossAxisAlignment.start,
                                    children: [
                                      Row(
                                        children: [
                                          StatusBadge(label: h.fromStatus ?? 'NEW', tone: BadgeTone.neutral),
                                          const Padding(
                                            padding: EdgeInsets.symmetric(horizontal: 6),
                                            child: Icon(Icons.arrow_forward, size: 14),
                                          ),
                                          StatusBadge(
                                            label: h.toStatus,
                                            tone: h.toStatus == 'DONE'
                                                ? BadgeTone.success
                                                : h.toStatus == 'DOING'
                                                    ? BadgeTone.warning
                                                    : BadgeTone.info,
                                          ),
                                          const Spacer(),
                                          Text(Formatters.formatDateTime(h.changedAt), style: Theme.of(ctx).textTheme.bodySmall),
                                        ],
                                      ),
                                      const SizedBox(height: 4),
                                      Text('By ${h.changedByName ?? 'Unknown'}', style: Theme.of(ctx).textTheme.bodySmall),
                                      if (h.note != null && h.note!.isNotEmpty)
                                        Padding(
                                          padding: const EdgeInsets.only(top: 2),
                                          child: Text(h.note!, style: const TextStyle(fontSize: 12.5)),
                                        ),
                                    ],
                                  );
                                },
                              ),
                            ),
            ),
            actions: [
              TextButton(onPressed: () => Navigator.of(ctx).pop(), child: const Text('Close')),
            ],
          );
        },
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final user = ref.watch(authControllerProvider).user;
    final isManagerOrSuper = user != null && (user.isSuperAdmin || _project?.managerId == user.id);

    final todo = _tasks.where((t) => t.status == 'TODO').toList();
    final doing = _tasks.where((t) => t.status == 'DOING').toList();
    final done = _tasks.where((t) => t.status == 'DONE').toList();
    final activeDoing = doing.isNotEmpty ? doing.first : null;

    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        PageHeader(
          breadcrumb: InkWell(
            onTap: () => context.go('/projects/${widget.projectId}'),
            child: const Text('← Back to Project Details', style: TextStyle(color: AppColors.brand, fontSize: 12.5)),
          ),
          title: _project?.name ?? 'Kanban Board',
          subtitle: 'Strict WIP limit enforced: at most 1 task in DOING per project (API lock + PostgreSQL unique index)',
          actions: [
            if (_syncing && !_loading) const StatusBadge(label: 'Syncing...', tone: BadgeTone.info),
            OutlinedButton.icon(onPressed: _syncing ? null : _load, icon: const Icon(Icons.refresh, size: 16), label: const Text('Refresh Board')),
          ],
        ),
        if (!_loading && _error == null)
          Container(
            margin: const EdgeInsets.only(bottom: 18),
            padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
            decoration: BoxDecoration(
              color: (activeDoing != null ? AppColors.warning : AppColors.success).withValues(alpha: 0.1),
              borderRadius: BorderRadius.circular(10),
              border: Border.all(
                color: (activeDoing != null ? AppColors.warning : AppColors.success).withValues(alpha: 0.4),
              ),
            ),
            child: Text(
              activeDoing != null
                  ? 'Active task in progress: "${activeDoing.title}" (${activeDoing.assigneeName ?? 'Unassigned'}) — Complete or pause it before starting another.'
                  : 'DOING slot is open! Drag one eligible TO DO task into DOING to begin work.',
              style: TextStyle(
                fontWeight: FontWeight.w600,
                fontSize: 13,
                color: activeDoing != null ? AppColors.warning : AppColors.success,
              ),
            ),
          ),
        if (_loading)
          const Padding(padding: EdgeInsets.all(48), child: Center(child: CircularProgressIndicator()))
        else if (_error != null)
          ErrorBanner(message: _error!, onRetry: _load)
        else
          LayoutBuilder(
            builder: (context, constraints) {
              final columns = [
                _buildColumn('TODO', 'TO DO', todo, AppColors.info, '${todo.length}', isManagerOrSuper, activeDoing != null),
                _buildColumn('DOING', 'DOING', doing, AppColors.warning, '${doing.length} / 1', isManagerOrSuper, activeDoing != null),
                _buildColumn('DONE', 'DONE', done, AppColors.success, '${done.length}', isManagerOrSuper, activeDoing != null),
              ];
              if (constraints.maxWidth >= 880) {
                return Row(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Expanded(child: columns[0]),
                    const SizedBox(width: 14),
                    Expanded(child: columns[1]),
                    const SizedBox(width: 14),
                    Expanded(child: columns[2]),
                  ],
                );
              }
              return Column(
                children: [columns[0], const SizedBox(height: 14), columns[1], const SizedBox(height: 14), columns[2]],
              );
            },
          ),
      ],
    );
  }

  Widget _buildColumn(
    String statusKey,
    String title,
    List<TaskDto> items,
    Color dotColor,
    String badgeText,
    bool isManagerOrSuper,
    bool doingSlotFull,
  ) {
    final isDark = Theme.of(context).brightness == Brightness.dark;
    return DragTarget<TaskDto>(
      onWillAcceptWithDetails: (details) => details.data.status != statusKey && _canMove(details.data),
      onAcceptWithDetails: (details) => _moveTask(details.data, statusKey),
      builder: (context, candidateData, rejectedData) {
        final hovering = candidateData.isNotEmpty;
        return AnimatedContainer(
          duration: const Duration(milliseconds: 140),
          constraints: const BoxConstraints(minHeight: 320),
          padding: const EdgeInsets.all(14),
          decoration: BoxDecoration(
            color: isDark ? const Color(0xFF0F172A) : const Color(0xFFF1F5F9),
            borderRadius: BorderRadius.circular(14),
            border: Border.all(
              color: hovering
                  ? AppColors.brand
                  : statusKey == 'DOING'
                      ? AppColors.warning.withValues(alpha: 0.45)
                      : Theme.of(context).dividerColor,
              width: hovering ? 2 : 1,
            ),
          ),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Row(
                children: [
                  Container(width: 9, height: 9, decoration: BoxDecoration(color: dotColor, shape: BoxShape.circle)),
                  const SizedBox(width: 8),
                  Text(title, style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 13, letterSpacing: 0.5)),
                  const Spacer(),
                  StatusBadge(
                    label: badgeText,
                    tone: statusKey == 'DOING' && doingSlotFull ? BadgeTone.warning : BadgeTone.neutral,
                  ),
                ],
              ),
              const SizedBox(height: 12),
              if (items.isEmpty)
                Padding(
                  padding: const EdgeInsets.symmetric(vertical: 42),
                  child: Center(
                    child: Text('No tasks here', style: Theme.of(context).textTheme.bodySmall),
                  ),
                )
              else
                ...items.map((t) {
                  final canMove = _canMove(t);
                  final card = _TaskCard(
                    task: t,
                    canMove: canMove,
                    syncing: _syncing,
                    doingSlotFull: doingSlotFull,
                    isManagerOrSuper: isManagerOrSuper,
                    onMove: (target) => _moveTask(t, target),
                    onHistory: () => _openHistory(t),
                  );
                  if (!canMove || _syncing) return Padding(padding: const EdgeInsets.only(bottom: 10), child: card);
                  return Padding(
                    padding: const EdgeInsets.only(bottom: 10),
                    child: Draggable<TaskDto>(
                      data: t,
                      feedback: Material(
                        elevation: 6,
                        borderRadius: BorderRadius.circular(12),
                        child: SizedBox(width: 280, child: card),
                      ),
                      childWhenDragging: Opacity(opacity: 0.35, child: card),
                      child: card,
                    ),
                  );
                }),
            ],
          ),
        );
      },
    );
  }
}

class _TaskCard extends StatelessWidget {
  final TaskDto task;
  final bool canMove;
  final bool syncing;
  final bool doingSlotFull;
  final bool isManagerOrSuper;
  final ValueChanged<String> onMove;
  final VoidCallback onHistory;

  const _TaskCard({
    required this.task,
    required this.canMove,
    required this.syncing,
    required this.doingSlotFull,
    required this.isManagerOrSuper,
    required this.onMove,
    required this.onHistory,
  });

  @override
  Widget build(BuildContext context) {
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(14),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                StatusBadge(label: task.priority, tone: priorityTone(task.priority)),
                const Spacer(),
                TextButton(
                  style: TextButton.styleFrom(
                    visualDensity: VisualDensity.compact,
                    padding: const EdgeInsets.symmetric(horizontal: 6),
                  ),
                  onPressed: onHistory,
                  child: const Text('History', style: TextStyle(fontSize: 11.5)),
                ),
              ],
            ),
            const SizedBox(height: 6),
            Text(task.title, style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 14)),
            if (task.description.isNotEmpty) ...[
              const SizedBox(height: 4),
              Text(task.description, maxLines: 3, overflow: TextOverflow.ellipsis, style: Theme.of(context).textTheme.bodySmall),
            ],
            const SizedBox(height: 10),
            Row(
              children: [
                const Icon(Icons.person_outline, size: 14),
                const SizedBox(width: 4),
                Expanded(child: Text(task.assigneeName ?? 'Unassigned', style: Theme.of(context).textTheme.bodySmall, overflow: TextOverflow.ellipsis)),
                if (task.dueDate != null) ...[
                  const Icon(Icons.calendar_today_outlined, size: 13),
                  const SizedBox(width: 4),
                  Text(Formatters.formatDate(task.dueDate, includeYear: false), style: Theme.of(context).textTheme.bodySmall),
                ],
              ],
            ),
            if (canMove) ...[
              const SizedBox(height: 10),
              Wrap(
                spacing: 6,
                runSpacing: 6,
                children: [
                  if (task.status == 'TODO')
                    FilledButton(
                      style: FilledButton.styleFrom(padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6), textStyle: const TextStyle(fontSize: 12)),
                      onPressed: (syncing || doingSlotFull) ? null : () => onMove('DOING'),
                      child: const Text('Start → Doing'),
                    ),
                  if (task.status == 'DOING') ...[
                    OutlinedButton(
                      style: OutlinedButton.styleFrom(padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6), textStyle: const TextStyle(fontSize: 12)),
                      onPressed: syncing ? null : () => onMove('TODO'),
                      child: const Text('← Pause'),
                    ),
                    FilledButton(
                      style: FilledButton.styleFrom(backgroundColor: AppColors.success, padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6), textStyle: const TextStyle(fontSize: 12)),
                      onPressed: syncing ? null : () => onMove('DONE'),
                      child: const Text('Complete →'),
                    ),
                  ],
                  if (task.status == 'DONE' && isManagerOrSuper)
                    OutlinedButton(
                      style: OutlinedButton.styleFrom(padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6), textStyle: const TextStyle(fontSize: 12)),
                      onPressed: syncing ? null : () => onMove('TODO'),
                      child: const Text('Reopen → To Do'),
                    ),
                ],
              ),
            ] else
              Padding(
                padding: const EdgeInsets.only(top: 8),
                child: Text('Assigned to another member', style: Theme.of(context).textTheme.bodySmall?.copyWith(fontStyle: FontStyle.italic)),
              ),
          ],
        ),
      ),
    );
  }
}
