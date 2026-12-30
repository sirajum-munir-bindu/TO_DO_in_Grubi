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

class ProjectDetailScreen extends ConsumerStatefulWidget {
  final String projectId;
  const ProjectDetailScreen({super.key, required this.projectId});

  @override
  ConsumerState<ProjectDetailScreen> createState() => _ProjectDetailScreenState();
}

class _ProjectDetailScreenState extends ConsumerState<ProjectDetailScreen> {
  ProjectDto? _project;
  List<ProjectMemberDto> _members = [];
  List<TaskDto> _tasks = [];
  List<AssignableMemberDto> _assignable = [];
  List<UserDto> _managers = [];
  ProjectMemberStatsResponse? _stats;
  String? _selectedMemberId;
  String? _selectedManagerId;
  bool _loading = true;
  String? _error;

  @override
  void initState() {
    super.initState();
    _load();
  }

  @override
  void didUpdateWidget(covariant ProjectDetailScreen oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.projectId != widget.projectId) _load();
  }

  Future<void> _load() async {
    setState(() {
      _loading = true;
      _error = null;
    });
    final projRepo = ref.read(projectRepositoryProvider);
    final taskRepo = ref.read(taskRepositoryProvider);
    final user = ref.read(authControllerProvider).user;
    try {
      final project = await projRepo.getById(widget.projectId);
      final members = await projRepo.listMembers(widget.projectId);
      final tasks = await taskRepo.listByProject(widget.projectId);
      final canManage = user != null && (user.isSuperAdmin || user.isAdmin || project.managerId == user.id);

      ProjectMemberStatsResponse? stats;
      List<AssignableMemberDto> assignable = [];
      List<UserDto> managers = [];
      if (canManage) {
        stats = await projRepo.getMemberStats(widget.projectId);
        if (user.hasPermission('projects:manage_members')) {
          assignable = await ref.read(userRepositoryProvider).listAssignableMembers();
        }
        if (user.hasRole('ADMIN')) {
          final usersRes = await ref.read(userRepositoryProvider).list(page: 1, pageSize: 100, isActive: 'true');
          managers = usersRes.data
              .where((u) => u.roles.contains('PROJECT_MANAGER') || u.roles.contains('ADMIN') || u.roles.contains('SUPER_ADMIN'))
              .toList();
        }
      }
      if (!mounted) return;
      setState(() {
        _project = project;
        _members = members;
        _tasks = tasks;
        _stats = stats;
        _assignable = assignable;
        _managers = managers;
        _selectedManagerId = project.managerId;
        _loading = false;
      });
    } catch (e) {
      if (!mounted) return;
      setState(() {
        _error = extractErrorMessage(e);
        _loading = false;
      });
    }
  }

  Future<void> _addMember() async {
    final uid = _selectedMemberId;
    if (uid == null || uid.isEmpty) return;
    try {
      final updated = await ref.read(projectRepositoryProvider).addMember(widget.projectId, uid);
      if (!mounted) return;
      setState(() {
        _members = updated;
        _selectedMemberId = null;
      });
      showToast(context, 'Member added to project.');
      await _load();
    } catch (e) {
      if (mounted) showToast(context, extractErrorMessage(e), isError: true);
    }
  }

  Future<void> _removeMember(ProjectMemberDto m) async {
    final ok = await showConfirmDialog(
      context,
      title: 'Remove Member',
      message: 'Remove ${m.fullName} from this project?',
      confirmLabel: 'Remove',
      destructive: true,
    );
    if (!ok) return;
    try {
      await ref.read(projectRepositoryProvider).removeMember(widget.projectId, m.userId);
      if (!mounted) return;
      showToast(context, 'Removed ${m.fullName}.');
      await _load();
    } catch (e) {
      if (mounted) showToast(context, extractErrorMessage(e), isError: true);
    }
  }

  Future<void> _assignManager() async {
    final mid = _selectedManagerId;
    if (mid == null || mid.isEmpty) return;
    try {
      await ref.read(projectRepositoryProvider).assignManager(widget.projectId, mid);
      if (!mounted) return;
      showToast(context, 'Project Manager updated.');
      await _load();
    } catch (e) {
      if (mounted) showToast(context, extractErrorMessage(e), isError: true);
    }
  }

  Future<void> _approve() async {
    try {
      await ref.read(projectRepositoryProvider).approve(widget.projectId);
      if (!mounted) return;
      showToast(context, 'Project approved.');
      await _load();
    } catch (e) {
      if (mounted) showToast(context, extractErrorMessage(e), isError: true);
    }
  }

  Future<void> _reject() async {
    final ctrl = TextEditingController();
    final reason = await showDialog<String?>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Reject Project'),
        content: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 420),
          child: TextField(controller: ctrl, maxLines: 3, decoration: const InputDecoration(labelText: 'Reason (optional)')),
        ),
        actions: [
          TextButton(onPressed: () => Navigator.of(ctx).pop('__CANCEL__'), child: const Text('Cancel')),
          FilledButton(
            style: FilledButton.styleFrom(backgroundColor: AppColors.danger),
            onPressed: () => Navigator.of(ctx).pop(ctrl.text),
            child: const Text('Reject'),
          ),
        ],
      ),
    );
    ctrl.dispose();
    if (reason == null || reason == '__CANCEL__') return;
    try {
      await ref.read(projectRepositoryProvider).reject(widget.projectId, reason);
      if (!mounted) return;
      showToast(context, 'Project rejected.');
      await _load();
    } catch (e) {
      if (mounted) showToast(context, extractErrorMessage(e), isError: true);
    }
  }

  Future<void> _deleteProject() async {
    final p = _project;
    if (p == null) return;
    final ok = await showConfirmDialog(
      context,
      title: 'Delete Project',
      message: 'Permanently delete "${p.name}" along with all tasks, history, and memberships?',
      confirmLabel: 'Delete',
      destructive: true,
    );
    if (!ok) return;
    try {
      await ref.read(projectRepositoryProvider).delete(widget.projectId);
      if (!mounted) return;
      showToast(context, 'Project deleted.');
      context.go('/projects');
    } catch (e) {
      if (mounted) showToast(context, extractErrorMessage(e), isError: true);
    }
  }

  Future<void> _openTaskModal({TaskDto? existing}) async {
    final titleCtrl = TextEditingController(text: existing?.title ?? '');
    final descCtrl = TextEditingController(text: existing?.description ?? '');
    final startCtrl = TextEditingController(text: existing?.startDate ?? '');
    final dueCtrl = TextEditingController(text: existing?.dueDate ?? '');
    String priority = existing?.priority ?? 'MEDIUM';
    String? assigneeId = existing?.assigneeId;
    String? modalError;
    bool saving = false;

    final saved = await showDialog<bool>(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setModalState) => AlertDialog(
          title: Text(existing == null ? 'Create New Task' : 'Edit Task'),
          content: SizedBox(
            width: 480,
            child: SingleChildScrollView(
              child: Column(
                mainAxisSize: MainAxisSize.min,
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  if (modalError != null)
                    Padding(
                      padding: const EdgeInsets.only(bottom: 10),
                      child: Text(modalError!, style: const TextStyle(color: AppColors.danger, fontSize: 13)),
                    ),
                  TextField(controller: titleCtrl, decoration: const InputDecoration(labelText: 'Title *')),
                  const SizedBox(height: 12),
                  TextField(controller: descCtrl, maxLines: 3, decoration: const InputDecoration(labelText: 'Description')),
                  const SizedBox(height: 12),
                  DropdownButtonFormField<String>(
                    initialValue: priority,
                    decoration: const InputDecoration(labelText: 'Priority'),
                    items: const ['LOW', 'MEDIUM', 'HIGH', 'URGENT'].map((p) => DropdownMenuItem(value: p, child: Text(p))).toList(),
                    onChanged: (v) => setModalState(() => priority = v ?? 'MEDIUM'),
                  ),
                  const SizedBox(height: 12),
                  DropdownButtonFormField<String?>(
                    initialValue: _members.any((m) => m.userId == assigneeId) ? assigneeId : null,
                    decoration: const InputDecoration(labelText: 'Assignee (project members)'),
                    items: [
                      const DropdownMenuItem(value: null, child: Text('Unassigned')),
                      ..._members.map((m) => DropdownMenuItem(value: m.userId, child: Text(m.fullName))),
                    ],
                    onChanged: (v) => setModalState(() => assigneeId = v),
                  ),
                  const SizedBox(height: 12),
                  Row(
                    children: [
                      Expanded(child: TextField(controller: startCtrl, decoration: const InputDecoration(labelText: 'Start Date', hintText: 'YYYY-MM-DD'))),
                      const SizedBox(width: 12),
                      Expanded(child: TextField(controller: dueCtrl, decoration: const InputDecoration(labelText: 'Due Date', hintText: 'YYYY-MM-DD'))),
                    ],
                  ),
                ],
              ),
            ),
          ),
          actions: [
            TextButton(onPressed: () => Navigator.of(ctx).pop(false), child: const Text('Cancel')),
            FilledButton(
              onPressed: saving
                  ? null
                  : () async {
                      if (titleCtrl.text.trim().isEmpty) {
                        setModalState(() => modalError = 'Task title is required.');
                        return;
                      }
                      setModalState(() {
                        saving = true;
                        modalError = null;
                      });
                      try {
                        final taskRepo = ref.read(taskRepositoryProvider);
                        if (existing == null) {
                          await taskRepo.create(
                            widget.projectId,
                            title: titleCtrl.text.trim(),
                            description: descCtrl.text.trim(),
                            assigneeId: assigneeId,
                            priority: priority,
                            startDate: startCtrl.text.trim().isEmpty ? null : startCtrl.text.trim(),
                            dueDate: dueCtrl.text.trim().isEmpty ? null : dueCtrl.text.trim(),
                          );
                        } else {
                          await taskRepo.update(
                            existing.id,
                            title: titleCtrl.text.trim(),
                            description: descCtrl.text.trim(),
                            assigneeId: assigneeId,
                            priority: priority,
                            startDate: startCtrl.text.trim().isEmpty ? null : startCtrl.text.trim(),
                            dueDate: dueCtrl.text.trim().isEmpty ? null : dueCtrl.text.trim(),
                          );
                        }
                        if (ctx.mounted) Navigator.of(ctx).pop(true);
                      } catch (e) {
                        setModalState(() {
                          saving = false;
                          modalError = extractErrorMessage(e);
                        });
                      }
                    },
              child: Text(existing == null ? 'Create Task' : 'Save Changes'),
            ),
          ],
        ),
      ),
    );
    titleCtrl.dispose();
    descCtrl.dispose();
    startCtrl.dispose();
    dueCtrl.dispose();
    if (saved == true && mounted) {
      showToast(context, existing == null ? 'Task created.' : 'Task updated.');
      await _load();
    }
  }

  @override
  Widget build(BuildContext context) {
    final user = ref.watch(authControllerProvider).user;
    if (_loading) return const Padding(padding: EdgeInsets.all(48), child: Center(child: CircularProgressIndicator()));
    if (_error != null) return ErrorBanner(message: _error!, onRetry: _load);
    final p = _project;
    if (p == null) return const EmptyState(title: 'Project not found', subtitle: 'It may have been deleted.');

    final canManage = user != null && (user.isSuperAdmin || user.isAdmin || p.managerId == user.id);
    final canCreateTask = user != null && (user.isSuperAdmin || p.managerId == user.id);
    final memberIds = _members.map((m) => m.userId).toSet();
    final availableUsers = _assignable.where((u) => !memberIds.contains(u.id)).toList();

    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        PageHeader(
          breadcrumb: InkWell(
            onTap: () => context.go('/projects'),
            child: const Text('← Back to Projects', style: TextStyle(color: AppColors.brand, fontSize: 12.5)),
          ),
          title: p.name,
          subtitle: p.description.isEmpty ? 'No description provided.' : p.description,
          actions: [
            if ((user?.hasRole('ADMIN') ?? false) && p.approvalStatus != 'APPROVED')
              FilledButton(onPressed: _approve, child: const Text('Approve Project')),
            if ((user?.hasRole('ADMIN') ?? false) && p.approvalStatus == 'PENDING_APPROVAL')
              OutlinedButton(style: OutlinedButton.styleFrom(foregroundColor: AppColors.danger), onPressed: _reject, child: const Text('Reject')),
            OutlinedButton.icon(onPressed: () => context.go('/projects/${p.id}/kanban'), icon: const Icon(Icons.view_kanban_outlined, size: 16), label: const Text('Open Kanban')),
            if (canCreateTask)
              FilledButton.icon(onPressed: () => _openTaskModal(), icon: const Icon(Icons.add, size: 16), label: const Text('New Task')),
            if (canManage)
              OutlinedButton.icon(
                style: OutlinedButton.styleFrom(foregroundColor: AppColors.danger),
                onPressed: _deleteProject,
                icon: const Icon(Icons.delete_outline, size: 16),
                label: const Text('Delete'),
              ),
          ],
        ),
        if (p.approvalStatus == 'PENDING_APPROVAL')
          const _ApprovalBanner(color: AppColors.warning, text: 'Pending Admin Approval: Assigned members will see this project once an Admin approves it.')
        else if (p.approvalStatus == 'REJECTED')
          _ApprovalBanner(color: AppColors.danger, text: 'Project Rejected: ${p.rejectionReason ?? 'No reason provided.'}')
        else if (p.approvedAt != null)
          _ApprovalBanner(color: AppColors.success, text: 'Approved${p.approvedByName != null ? ' by ${p.approvedByName}' : ''} on ${Formatters.formatDate(p.approvedAt)}.'),
        const SizedBox(height: 16),
        LayoutBuilder(
          builder: (context, constraints) {
            final cols = constraints.maxWidth >= 900 ? 4 : 2;
            final w = (constraints.maxWidth - (cols - 1) * 16) / cols;
            return Wrap(
              spacing: 16,
              runSpacing: 16,
              children: [
                SizedBox(width: w, child: StatCard(label: 'Status', value: p.status, hint: 'Manager: ${p.managerName ?? 'Unassigned'}', icon: Icons.flag_outlined)),
                SizedBox(width: w, child: StatCard(label: 'Members', value: '${_members.length}', hint: 'Assigned team seats', icon: Icons.group_outlined)),
                SizedBox(width: w, child: StatCard(label: 'Tasks', value: '${p.taskCounts.total}', hint: '${p.taskCounts.todo} To Do · ${p.taskCounts.doing} Doing · ${p.taskCounts.done} Done', icon: Icons.task_outlined)),
                SizedBox(width: w, child: StatCard(label: 'Completion', value: '${p.progressPercent}%', hint: 'Overall progress', trailing: SizedBox(width: 60, child: ProgressBar(percent: p.progressPercent)))),
              ],
            );
          },
        ),
        const SizedBox(height: 20),
        LayoutBuilder(
          builder: (context, constraints) {
            final sideBySide = constraints.maxWidth >= 920;
            final membersCard = Card(
              child: Padding(
                padding: const EdgeInsets.all(20),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: [
                    Text('Team Members', style: Theme.of(context).textTheme.titleMedium),
                    const SizedBox(height: 12),
                    if (canManage && availableUsers.isNotEmpty) ...[
                      Row(
                        children: [
                          Expanded(
                            child: DropdownButtonFormField<String?>(
                              initialValue: _selectedMemberId,
                              decoration: const InputDecoration(hintText: 'Select user to add...'),
                              items: availableUsers.map((u) => DropdownMenuItem(value: u.id, child: Text('${u.fullName} (${u.email})', overflow: TextOverflow.ellipsis))).toList(),
                              onChanged: (v) => setState(() => _selectedMemberId = v),
                            ),
                          ),
                          const SizedBox(width: 8),
                          FilledButton(onPressed: _selectedMemberId == null ? null : _addMember, child: const Text('Add')),
                        ],
                      ),
                      const SizedBox(height: 12),
                    ],
                    if (_members.isEmpty)
                      const EmptyState(title: 'No members assigned', subtitle: 'Add employees to assign tasks.')
                    else
                      ..._members.map(
                        (m) => Padding(
                          padding: const EdgeInsets.symmetric(vertical: 6),
                          child: Row(
                            children: [
                              CircleAvatar(radius: 15, child: Text(Formatters.initials(m.fullName), style: const TextStyle(fontSize: 11))),
                              const SizedBox(width: 10),
                              Expanded(
                                child: Column(
                                  crossAxisAlignment: CrossAxisAlignment.start,
                                  children: [
                                    Text(m.fullName, style: const TextStyle(fontWeight: FontWeight.w600)),
                                    Text(m.email, style: Theme.of(context).textTheme.bodySmall),
                                  ],
                                ),
                              ),
                              if (canManage)
                                TextButton(
                                  style: TextButton.styleFrom(foregroundColor: AppColors.danger),
                                  onPressed: () => _removeMember(m),
                                  child: const Text('Remove'),
                                ),
                            ],
                          ),
                        ),
                      ),
                    if ((user?.hasRole('ADMIN') ?? false) && _managers.isNotEmpty) ...[
                      const Divider(height: 28),
                      Text('Assign Project Manager', style: Theme.of(context).textTheme.bodySmall?.copyWith(fontWeight: FontWeight.w600)),
                      const SizedBox(height: 8),
                      Row(
                        children: [
                          Expanded(
                            child: DropdownButtonFormField<String?>(
                              initialValue: _managers.any((m) => m.id == _selectedManagerId) ? _selectedManagerId : null,
                              decoration: const InputDecoration(hintText: 'Select manager...'),
                              items: _managers.map((m) => DropdownMenuItem(value: m.id, child: Text(m.fullName))).toList(),
                              onChanged: (v) => setState(() => _selectedManagerId = v),
                            ),
                          ),
                          const SizedBox(width: 8),
                          OutlinedButton(onPressed: _selectedManagerId == null ? null : _assignManager, child: const Text('Save')),
                        ],
                      ),
                    ],
                  ],
                ),
              ),
            );

            final tasksCard = Card(
              child: Padding(
                padding: const EdgeInsets.all(20),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: [
                    Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        Text('Tasks (${_tasks.length})', style: Theme.of(context).textTheme.titleMedium),
                        TextButton(onPressed: () => context.go('/projects/${p.id}/kanban'), child: const Text('Open Board →')),
                      ],
                    ),
                    const SizedBox(height: 12),
                    if (_tasks.isEmpty)
                      const EmptyState(title: 'No tasks yet', subtitle: 'Create a task to populate the Kanban board.')
                    else
                      ListView.separated(
                        shrinkWrap: true,
                        physics: const NeverScrollableScrollPhysics(),
                        itemCount: _tasks.length,
                        separatorBuilder: (_, __) => const Divider(height: 14),
                        itemBuilder: (_, idx) {
                          final t = _tasks[idx];
                          return Row(
                            children: [
                              StatusBadge(label: t.priority, tone: priorityTone(t.priority)),
                              const SizedBox(width: 8),
                              StatusBadge(
                                label: t.status,
                                tone: t.status == 'DONE' ? BadgeTone.success : t.status == 'DOING' ? BadgeTone.warning : BadgeTone.neutral,
                              ),
                              const SizedBox(width: 10),
                              Expanded(
                                child: Column(
                                  crossAxisAlignment: CrossAxisAlignment.start,
                                  children: [
                                    Text(t.title, style: const TextStyle(fontWeight: FontWeight.w600)),
                                    Text(
                                      '${t.assigneeName ?? 'Unassigned'}${t.dueDate != null ? ' · Due ${Formatters.formatDate(t.dueDate)}' : ''}',
                                      style: Theme.of(context).textTheme.bodySmall,
                                    ),
                                  ],
                                ),
                              ),
                              if (canCreateTask)
                                IconButton(
                                  tooltip: 'Edit task',
                                  icon: const Icon(Icons.edit_outlined, size: 17),
                                  onPressed: () => _openTaskModal(existing: t),
                                ),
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
                  Expanded(flex: 4, child: membersCard),
                  const SizedBox(width: 16),
                  Expanded(flex: 6, child: tasksCard),
                ],
              );
            }
            return Column(children: [membersCard, const SizedBox(height: 16), tasksCard]);
          },
        ),
        if (_stats != null) ...[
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
                      Text('Team Member Task Statistics', style: Theme.of(context).textTheme.titleMedium),
                      if (_stats!.unassignedTasks > 0)
                        StatusBadge(label: '${_stats!.unassignedTasks} unassigned', tone: BadgeTone.warning),
                    ],
                  ),
                  const SizedBox(height: 12),
                  MemberStatsTable(stats: _stats!),
                ],
              ),
            ),
          ),
        ],
      ],
    );
  }
}

class _ApprovalBanner extends StatelessWidget {
  final Color color;
  final String text;
  const _ApprovalBanner({required this.color, required this.text});

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 11),
      decoration: BoxDecoration(
        color: color.withValues(alpha: 0.1),
        borderRadius: BorderRadius.circular(10),
        border: Border.all(color: color.withValues(alpha: 0.4)),
      ),
      child: Text(text, style: TextStyle(color: color, fontWeight: FontWeight.w600, fontSize: 13)),
    );
  }
}
