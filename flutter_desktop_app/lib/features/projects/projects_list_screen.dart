import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../app/theme/app_theme.dart';
import '../../core/errors/api_exception.dart';
import '../../core/repositories/etpm_repositories.dart';
import '../../core/utils/csv_exporter.dart';
import '../../core/utils/formatters.dart';
import '../../core/widgets/common_widgets.dart';
import '../../features/authentication/auth_controller.dart';
import '../../shared/models/api_models.dart';

class ProjectsListScreen extends ConsumerStatefulWidget {
  const ProjectsListScreen({super.key});

  @override
  ConsumerState<ProjectsListScreen> createState() => _ProjectsListScreenState();
}

class _ProjectsListScreenState extends ConsumerState<ProjectsListScreen> {
  final _searchCtrl = TextEditingController();
  String _statusFilter = '';
  String _approvalFilter = '';
  List<ProjectDto> _projects = [];
  PaginationMeta? _meta;
  bool _loading = true;
  String? _error;

  @override
  void initState() {
    super.initState();
    _load(1);
  }

  @override
  void dispose() {
    _searchCtrl.dispose();
    super.dispose();
  }

  Future<void> _load(int page) async {
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      final res = await ref.read(projectRepositoryProvider).list(
            page: page,
            pageSize: 20,
            search: _searchCtrl.text,
            status: _statusFilter.isEmpty ? null : _statusFilter,
            approvalStatus: _approvalFilter.isEmpty ? null : _approvalFilter,
          );
      if (!mounted) return;
      setState(() {
        _projects = res.data;
        _meta = res.meta;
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

  Future<void> _exportCsv() async {
    try {
      final path = await CsvExporter.saveCsv(
        suggestedName: 'etpm-projects.csv',
        headers: ['Name', 'Manager', 'Approval', 'Status', 'Start Date', 'End Date', 'Members', 'Total Tasks', 'Progress %'],
        rows: _projects
            .map((p) => [
                  p.name,
                  p.managerName ?? 'Unassigned',
                  p.approvalStatus,
                  p.status,
                  p.startDate ?? '',
                  p.endDate ?? '',
                  p.memberCount,
                  p.taskCounts.total,
                  p.progressPercent,
                ])
            .toList(),
      );
      if (path != null && mounted) showToast(context, 'Exported CSV to $path');
    } catch (e) {
      if (mounted) showToast(context, extractErrorMessage(e, 'CSV export failed.'), isError: true);
    }
  }

  Future<void> _openCreateModal() async {
    final user = ref.read(authControllerProvider).user;
    final isAdminOrSuper = user != null && (user.isSuperAdmin || user.isAdmin);
    List<AssignableMemberDto> assignable = [];
    List<UserDto> managers = [];
    try {
      if (user?.hasPermission('projects:manage_members') ?? false) {
        assignable = await ref.read(userRepositoryProvider).listAssignableMembers();
      }
      if (isAdminOrSuper) {
        final usersPage = await ref.read(userRepositoryProvider).list(page: 1, pageSize: 100, isActive: 'true');
        managers = usersPage.data
            .where((u) => u.roles.contains('PROJECT_MANAGER') || u.roles.contains('ADMIN') || u.roles.contains('SUPER_ADMIN'))
            .toList();
      }
    } catch (_) {}

    if (!mounted) return;
    final nameCtrl = TextEditingController();
    final descCtrl = TextEditingController();
    final startCtrl = TextEditingController();
    final endCtrl = TextEditingController();
    String status = 'PLANNING';
    String? managerId;
    final selectedMembers = <String>{};
    String? modalError;
    bool saving = false;

    final created = await showDialog<bool>(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setModalState) => AlertDialog(
          title: const Text('Create New Project'),
          content: SizedBox(
            width: 520,
            child: SingleChildScrollView(
              child: Column(
                mainAxisSize: MainAxisSize.min,
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  if (modalError != null)
                    Padding(
                      padding: const EdgeInsets.only(bottom: 12),
                      child: Text(modalError!, style: const TextStyle(color: AppColors.danger, fontSize: 13)),
                    ),
                  TextField(controller: nameCtrl, decoration: const InputDecoration(labelText: 'Project Name *')),
                  const SizedBox(height: 12),
                  TextField(controller: descCtrl, maxLines: 3, decoration: const InputDecoration(labelText: 'Description')),
                  const SizedBox(height: 12),
                  Row(
                    children: [
                      Expanded(
                        child: TextField(controller: startCtrl, decoration: const InputDecoration(labelText: 'Start Date', hintText: 'YYYY-MM-DD')),
                      ),
                      const SizedBox(width: 12),
                      Expanded(
                        child: TextField(controller: endCtrl, decoration: const InputDecoration(labelText: 'End Date', hintText: 'YYYY-MM-DD')),
                      ),
                    ],
                  ),
                  const SizedBox(height: 12),
                  DropdownButtonFormField<String>(
                    initialValue: status,
                    decoration: const InputDecoration(labelText: 'Status'),
                    items: const ['PLANNING', 'ACTIVE', 'ON_HOLD', 'COMPLETED', 'ARCHIVED']
                        .map((s) => DropdownMenuItem(value: s, child: Text(s)))
                        .toList(),
                    onChanged: (v) => setModalState(() => status = v ?? 'PLANNING'),
                  ),
                  if (isAdminOrSuper && managers.isNotEmpty) ...[
                    const SizedBox(height: 12),
                    DropdownButtonFormField<String?>(
                      initialValue: managerId,
                      decoration: const InputDecoration(labelText: 'Project Manager (optional)'),
                      items: [
                        const DropdownMenuItem(value: null, child: Text('Unassigned')),
                        ...managers.map((m) => DropdownMenuItem(value: m.id, child: Text('${m.fullName} (${m.email})'))),
                      ],
                      onChanged: (v) => setModalState(() => managerId = v),
                    ),
                  ],
                  if (assignable.isNotEmpty) ...[
                    const SizedBox(height: 14),
                    Text('Initial Team Members', style: Theme.of(ctx).textTheme.bodySmall?.copyWith(fontWeight: FontWeight.w600)),
                    const SizedBox(height: 6),
                    Wrap(
                      spacing: 6,
                      runSpacing: 6,
                      children: assignable
                          .map(
                            (m) => FilterChip(
                              label: Text(m.fullName),
                              selected: selectedMembers.contains(m.id),
                              onSelected: (sel) => setModalState(() {
                                if (sel) {
                                  selectedMembers.add(m.id);
                                } else {
                                  selectedMembers.remove(m.id);
                                }
                              }),
                            ),
                          )
                          .toList(),
                    ),
                  ],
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
                      if (nameCtrl.text.trim().isEmpty) {
                        setModalState(() => modalError = 'Project name is required.');
                        return;
                      }
                      setModalState(() {
                        saving = true;
                        modalError = null;
                      });
                      try {
                        await ref.read(projectRepositoryProvider).create(
                              name: nameCtrl.text.trim(),
                              description: descCtrl.text.trim(),
                              startDate: startCtrl.text.trim().isEmpty ? null : startCtrl.text.trim(),
                              endDate: endCtrl.text.trim().isEmpty ? null : endCtrl.text.trim(),
                              managerId: managerId,
                              status: status,
                              memberIds: selectedMembers.toList(),
                            );
                        if (ctx.mounted) Navigator.of(ctx).pop(true);
                      } catch (e) {
                        setModalState(() {
                          saving = false;
                          modalError = extractErrorMessage(e);
                        });
                      }
                    },
              child: saving ? const SizedBox(width: 16, height: 16, child: CircularProgressIndicator(strokeWidth: 2, color: Colors.white)) : const Text('Create Project'),
            ),
          ],
        ),
      ),
    );
    nameCtrl.dispose();
    descCtrl.dispose();
    startCtrl.dispose();
    endCtrl.dispose();
    if (created == true && mounted) {
      showToast(context, 'Project created successfully.');
      await _load(1);
    }
  }

  Future<void> _approve(ProjectDto p) async {
    try {
      await ref.read(projectRepositoryProvider).approve(p.id);
      if (!mounted) return;
      showToast(context, 'Approved "${p.name}".');
      await _load(_meta?.page ?? 1);
    } catch (e) {
      if (mounted) showToast(context, extractErrorMessage(e), isError: true);
    }
  }

  Future<void> _delete(ProjectDto p) async {
    final ok = await showConfirmDialog(
      context,
      title: 'Delete Project',
      message: 'Permanently delete "${p.name}" along with all its tasks, history, and memberships?',
      confirmLabel: 'Delete',
      destructive: true,
    );
    if (!ok) return;
    try {
      await ref.read(projectRepositoryProvider).delete(p.id);
      if (!mounted) return;
      showToast(context, 'Deleted "${p.name}".');
      await _load(_meta?.page ?? 1);
    } catch (e) {
      if (mounted) showToast(context, extractErrorMessage(e), isError: true);
    }
  }

  @override
  Widget build(BuildContext context) {
    final user = ref.watch(authControllerProvider).user;
    final canCreate = user?.hasPermission('projects:create') ?? false;
    final showApprovalFilter = user != null && (user.hasRole('ADMIN') || user.hasRole('PROJECT_MANAGER'));

    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        PageHeader(
          title: 'Projects',
          subtitle: 'Browse projects, assign team members, track approval & launch Kanban boards',
          actions: [
            OutlinedButton.icon(onPressed: _projects.isEmpty ? null : _exportCsv, icon: const Icon(Icons.download_outlined, size: 16), label: const Text('Export CSV')),
            OutlinedButton.icon(onPressed: () => _load(_meta?.page ?? 1), icon: const Icon(Icons.refresh, size: 16), label: const Text('Refresh')),
            if (canCreate)
              FilledButton.icon(onPressed: _openCreateModal, icon: const Icon(Icons.add, size: 16), label: const Text('New Project')),
          ],
        ),
        Card(
          child: Padding(
            padding: const EdgeInsets.all(20),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Wrap(
                  spacing: 10,
                  runSpacing: 10,
                  crossAxisAlignment: WrapCrossAlignment.center,
                  children: [
                    SizedBox(
                      width: 240,
                      child: TextField(
                        controller: _searchCtrl,
                        onSubmitted: (_) => _load(1),
                        decoration: const InputDecoration(hintText: 'Search projects...', prefixIcon: Icon(Icons.search, size: 18)),
                      ),
                    ),
                    SizedBox(
                      width: 170,
                      child: DropdownButtonFormField<String>(
                        initialValue: _statusFilter,
                        decoration: const InputDecoration(labelText: 'Status'),
                        items: const [
                          DropdownMenuItem(value: '', child: Text('All statuses')),
                          DropdownMenuItem(value: 'PLANNING', child: Text('Planning')),
                          DropdownMenuItem(value: 'ACTIVE', child: Text('Active')),
                          DropdownMenuItem(value: 'ON_HOLD', child: Text('On Hold')),
                          DropdownMenuItem(value: 'COMPLETED', child: Text('Completed')),
                          DropdownMenuItem(value: 'ARCHIVED', child: Text('Archived')),
                        ],
                        onChanged: (v) {
                          setState(() => _statusFilter = v ?? '');
                          _load(1);
                        },
                      ),
                    ),
                    if (showApprovalFilter)
                      SizedBox(
                        width: 190,
                        child: DropdownButtonFormField<String>(
                          initialValue: _approvalFilter,
                          decoration: const InputDecoration(labelText: 'Approval'),
                          items: const [
                            DropdownMenuItem(value: '', child: Text('All approvals')),
                            DropdownMenuItem(value: 'PENDING_APPROVAL', child: Text('Pending Approval')),
                            DropdownMenuItem(value: 'APPROVED', child: Text('Approved')),
                            DropdownMenuItem(value: 'REJECTED', child: Text('Rejected')),
                          ],
                          onChanged: (v) {
                            setState(() => _approvalFilter = v ?? '');
                            _load(1);
                          },
                        ),
                      ),
                    OutlinedButton(onPressed: () => _load(1), child: const Text('Filter')),
                  ],
                ),
                const SizedBox(height: 16),
                if (_loading)
                  const Padding(padding: EdgeInsets.all(36), child: Center(child: CircularProgressIndicator()))
                else if (_error != null)
                  ErrorBanner(message: _error!, onRetry: () => _load(1))
                else if (_projects.isEmpty)
                  EmptyState(
                    title: 'No projects found',
                    subtitle: showApprovalFilter
                        ? 'Create a project or adjust your filters.'
                        : 'Approved projects you are assigned to will appear here.',
                  )
                else ...[
                  SingleChildScrollView(
                    scrollDirection: Axis.horizontal,
                    child: DataTable(
                      headingRowHeight: 42,
                      dataRowMinHeight: 54,
                      columns: const [
                        DataColumn(label: Text('PROJECT')),
                        DataColumn(label: Text('MANAGER')),
                        DataColumn(label: Text('APPROVAL')),
                        DataColumn(label: Text('STATUS')),
                        DataColumn(label: Text('TIMELINE')),
                        DataColumn(label: Text('MEMBERS'), numeric: true),
                        DataColumn(label: Text('PROGRESS')),
                        DataColumn(label: Text('ACTIONS')),
                      ],
                      rows: _projects.map((p) {
                        final canDel = user != null && (user.isSuperAdmin || user.isAdmin || p.managerId == user.id);
                        return DataRow(
                          cells: [
                            DataCell(
                              ConstrainedBox(
                                constraints: const BoxConstraints(maxWidth: 260),
                                child: Column(
                                  crossAxisAlignment: CrossAxisAlignment.start,
                                  mainAxisAlignment: MainAxisAlignment.center,
                                  children: [
                                    InkWell(
                                      onTap: () => context.go('/projects/${p.id}'),
                                      child: Text(p.name, style: const TextStyle(fontWeight: FontWeight.w600, color: AppColors.brand)),
                                    ),
                                    Text(
                                      p.description.isEmpty ? '—' : p.description,
                                      maxLines: 1,
                                      overflow: TextOverflow.ellipsis,
                                      style: Theme.of(context).textTheme.bodySmall,
                                    ),
                                  ],
                                ),
                              ),
                            ),
                            DataCell(Text(p.managerName ?? 'Unassigned')),
                            DataCell(StatusBadge(label: Formatters.formatApproval(p.approvalStatus), tone: approvalTone(p.approvalStatus))),
                            DataCell(StatusBadge(label: p.status, tone: BadgeTone.info)),
                            DataCell(Text('${Formatters.formatDate(p.startDate)} → ${Formatters.formatDate(p.endDate)}', style: const TextStyle(fontSize: 12))),
                            DataCell(Text('${p.memberCount}')),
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
                              Row(
                                mainAxisSize: MainAxisSize.min,
                                children: [
                                  if ((user?.hasRole('ADMIN') ?? false) && p.approvalStatus == 'PENDING_APPROVAL') ...[
                                    FilledButton(onPressed: () => _approve(p), child: const Text('Approve')),
                                    const SizedBox(width: 6),
                                  ],
                                  OutlinedButton(onPressed: () => context.go('/projects/${p.id}'), child: const Text('Details')),
                                  const SizedBox(width: 6),
                                  OutlinedButton(onPressed: () => context.go('/projects/${p.id}/kanban'), child: const Text('Kanban')),
                                  if (canDel) ...[
                                    const SizedBox(width: 6),
                                    IconButton(
                                      tooltip: 'Delete project',
                                      icon: const Icon(Icons.delete_outline, color: AppColors.danger, size: 18),
                                      onPressed: () => _delete(p),
                                    ),
                                  ],
                                ],
                              ),
                            ),
                          ],
                        );
                      }).toList(),
                    ),
                  ),
                  if (_meta != null)
                    PaginationBar(meta: _meta!, onPageChanged: _load, unitLabel: 'projects'),
                ],
              ],
            ),
          ),
        ),
      ],
    );
  }
}
