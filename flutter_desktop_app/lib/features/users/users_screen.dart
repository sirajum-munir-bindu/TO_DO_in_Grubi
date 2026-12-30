import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../app/theme/app_theme.dart';
import '../../core/errors/api_exception.dart';
import '../../core/repositories/etpm_repositories.dart';
import '../../core/utils/csv_exporter.dart';
import '../../core/utils/formatters.dart';
import '../../core/widgets/common_widgets.dart';
import '../../features/authentication/auth_controller.dart';
import '../../shared/models/api_models.dart';

class UsersScreen extends ConsumerStatefulWidget {
  const UsersScreen({super.key});

  @override
  ConsumerState<UsersScreen> createState() => _UsersScreenState();
}

class _UsersScreenState extends ConsumerState<UsersScreen> {
  final _searchCtrl = TextEditingController();
  String _roleFilter = '';
  String _activeFilter = '';
  List<UserDto> _users = [];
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
      final res = await ref.read(userRepositoryProvider).list(
            page: page,
            pageSize: 20,
            search: _searchCtrl.text,
            role: _roleFilter.isEmpty ? null : _roleFilter,
            isActive: _activeFilter.isEmpty ? null : _activeFilter,
          );
      if (!mounted) return;
      setState(() {
        _users = res.data;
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
        suggestedName: 'etpm-users.csv',
        headers: ['Full Name', 'Email', 'Roles', 'Active', 'Last Login'],
        rows: _users
            .map((u) => [u.fullName, u.email, u.roles.join('; '), u.isActive, u.lastLoginAt ?? 'Never'])
            .toList(),
      );
      if (path != null && mounted) showToast(context, 'Exported CSV to $path');
    } catch (e) {
      if (mounted) showToast(context, extractErrorMessage(e, 'CSV export failed.'), isError: true);
    }
  }

  Future<void> _openCreateModal() async {
    final currentUser = ref.read(authControllerProvider).user;
    final availableRoles = (currentUser?.hasExactRole('SUPER_ADMIN') ?? false)
        ? const ['SUPER_ADMIN', 'ADMIN', 'PROJECT_MANAGER', 'EMPLOYEE']
        : const ['PROJECT_MANAGER', 'EMPLOYEE'];

    final nameCtrl = TextEditingController();
    final emailCtrl = TextEditingController();
    final pwdCtrl = TextEditingController();
    String selectedRole = 'EMPLOYEE';
    String? modalError;
    bool saving = false;

    final created = await showDialog<bool>(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setModalState) => AlertDialog(
          title: const Text('Create User Account'),
          content: SizedBox(
            width: 440,
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                if (modalError != null)
                  Padding(
                    padding: const EdgeInsets.only(bottom: 10),
                    child: Text(modalError!, style: const TextStyle(color: AppColors.danger, fontSize: 13)),
                  ),
                TextField(controller: nameCtrl, decoration: const InputDecoration(labelText: 'Full Name *')),
                const SizedBox(height: 12),
                TextField(controller: emailCtrl, decoration: const InputDecoration(labelText: 'Work Email *')),
                const SizedBox(height: 12),
                TextField(controller: pwdCtrl, obscureText: true, decoration: const InputDecoration(labelText: 'Temporary Password *', helperText: 'Min 10 chars, uppercase, lowercase & digit')),
                const SizedBox(height: 12),
                DropdownButtonFormField<String>(
                  initialValue: selectedRole,
                  decoration: const InputDecoration(labelText: 'Role'),
                  items: availableRoles.map((r) => DropdownMenuItem(value: r, child: Text(Formatters.formatRole(r)))).toList(),
                  onChanged: (v) => setModalState(() => selectedRole = v ?? 'EMPLOYEE'),
                ),
              ],
            ),
          ),
          actions: [
            TextButton(onPressed: () => Navigator.of(ctx).pop(false), child: const Text('Cancel')),
            FilledButton(
              onPressed: saving
                  ? null
                  : () async {
                      if (nameCtrl.text.trim().isEmpty || !Formatters.isValidEmail(emailCtrl.text)) {
                        setModalState(() => modalError = 'Enter a valid full name and email.');
                        return;
                      }
                      final pwdErr = Formatters.validatePasswordPolicy(pwdCtrl.text);
                      if (pwdErr != null) {
                        setModalState(() => modalError = pwdErr);
                        return;
                      }
                      setModalState(() {
                        saving = true;
                        modalError = null;
                      });
                      try {
                        await ref.read(userRepositoryProvider).create(
                              email: emailCtrl.text.trim(),
                              fullName: nameCtrl.text.trim(),
                              password: pwdCtrl.text,
                              roles: [selectedRole],
                            );
                        if (ctx.mounted) Navigator.of(ctx).pop(true);
                      } catch (e) {
                        setModalState(() {
                          saving = false;
                          modalError = extractErrorMessage(e);
                        });
                      }
                    },
              child: const Text('Create User'),
            ),
          ],
        ),
      ),
    );
    nameCtrl.dispose();
    emailCtrl.dispose();
    pwdCtrl.dispose();
    if (created == true && mounted) {
      showToast(context, 'User account created.');
      await _load(1);
    }
  }

  Future<void> _openChangeRole(UserDto target) async {
    final currentUser = ref.read(authControllerProvider).user;
    final availableRoles = (currentUser?.hasExactRole('SUPER_ADMIN') ?? false)
        ? const ['SUPER_ADMIN', 'ADMIN', 'PROJECT_MANAGER', 'EMPLOYEE']
        : const ['PROJECT_MANAGER', 'EMPLOYEE'];

    final selected = target.roles.where(availableRoles.contains).toSet();
    if (selected.isEmpty) selected.add(availableRoles.last);
    String? modalError;
    bool saving = false;

    final updated = await showDialog<bool>(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setModalState) => AlertDialog(
          title: Text('Change Roles — ${target.fullName}'),
          content: SizedBox(
            width: 400,
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                if (modalError != null)
                  Padding(
                    padding: const EdgeInsets.only(bottom: 10),
                    child: Text(modalError!, style: const TextStyle(color: AppColors.danger, fontSize: 13)),
                  ),
                Wrap(
                  spacing: 8,
                  runSpacing: 8,
                  children: availableRoles
                      .map(
                        (r) => FilterChip(
                          label: Text(Formatters.formatRole(r)),
                          selected: selected.contains(r),
                          onSelected: (sel) => setModalState(() {
                            if (sel) {
                              selected.add(r);
                            } else {
                              selected.remove(r);
                            }
                          }),
                        ),
                      )
                      .toList(),
                ),
              ],
            ),
          ),
          actions: [
            TextButton(onPressed: () => Navigator.of(ctx).pop(false), child: const Text('Cancel')),
            FilledButton(
              onPressed: saving
                  ? null
                  : () async {
                      if (selected.isEmpty) {
                        setModalState(() => modalError = 'Select at least one role.');
                        return;
                      }
                      setModalState(() {
                        saving = true;
                        modalError = null;
                      });
                      try {
                        await ref.read(userRepositoryProvider).updateRoles(target.id, selected.toList());
                        if (ctx.mounted) Navigator.of(ctx).pop(true);
                      } catch (e) {
                        setModalState(() {
                          saving = false;
                          modalError = extractErrorMessage(e);
                        });
                      }
                    },
              child: const Text('Save Roles'),
            ),
          ],
        ),
      ),
    );
    if (updated == true && mounted) {
      showToast(context, 'Updated roles for ${target.fullName}.');
      await _load(_meta?.page ?? 1);
    }
  }

  Future<void> _deactivate(UserDto u) async {
    final ok = await showConfirmDialog(
      context,
      title: 'Deactivate Account',
      message: 'Deactivate ${u.fullName}? All active refresh tokens and sessions will be revoked immediately.',
      confirmLabel: 'Deactivate',
      destructive: true,
    );
    if (!ok) return;
    try {
      await ref.read(userRepositoryProvider).deactivate(u.id);
      if (!mounted) return;
      showToast(context, 'Deactivated ${u.fullName}.');
      await _load(_meta?.page ?? 1);
    } catch (e) {
      if (mounted) showToast(context, extractErrorMessage(e), isError: true);
    }
  }

  Future<void> _deletePermanent(UserDto u) async {
    final ok = await showConfirmDialog(
      context,
      title: 'Permanently Delete User',
      message: 'Permanently delete ${u.fullName}? Only allowed if they have no referenced projects, tasks, or history.',
      confirmLabel: 'Delete Permanently',
      destructive: true,
    );
    if (!ok) return;
    try {
      await ref.read(userRepositoryProvider).deletePermanent(u.id);
      if (!mounted) return;
      showToast(context, 'Deleted ${u.fullName}.');
      await _load(_meta?.page ?? 1);
    } catch (e) {
      if (mounted) showToast(context, extractErrorMessage(e), isError: true);
    }
  }

  @override
  Widget build(BuildContext context) {
    final currentUser = ref.watch(authControllerProvider).user;
    final isExactSuper = currentUser?.hasExactRole('SUPER_ADMIN') ?? false;

    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        PageHeader(
          title: 'User Management',
          subtitle: 'Create accounts, assign roles, and manage organizational access',
          actions: [
            OutlinedButton.icon(onPressed: _users.isEmpty ? null : _exportCsv, icon: const Icon(Icons.download_outlined, size: 16), label: const Text('Export CSV')),
            OutlinedButton.icon(onPressed: () => _load(_meta?.page ?? 1), icon: const Icon(Icons.refresh, size: 16), label: const Text('Refresh')),
            FilledButton.icon(onPressed: _openCreateModal, icon: const Icon(Icons.person_add_outlined, size: 16), label: const Text('New User')),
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
                        decoration: const InputDecoration(hintText: 'Search name or email...', prefixIcon: Icon(Icons.search, size: 18)),
                      ),
                    ),
                    SizedBox(
                      width: 180,
                      child: DropdownButtonFormField<String>(
                        initialValue: _roleFilter,
                        decoration: const InputDecoration(labelText: 'Role'),
                        items: [
                          const DropdownMenuItem(value: '', child: Text('All roles')),
                          if (isExactSuper) ...const [
                            DropdownMenuItem(value: 'SUPER_ADMIN', child: Text('Super Admin')),
                            DropdownMenuItem(value: 'ADMIN', child: Text('Admin')),
                          ],
                          const DropdownMenuItem(value: 'PROJECT_MANAGER', child: Text('Project Manager')),
                          const DropdownMenuItem(value: 'EMPLOYEE', child: Text('Employee')),
                        ],
                        onChanged: (v) {
                          setState(() => _roleFilter = v ?? '');
                          _load(1);
                        },
                      ),
                    ),
                    SizedBox(
                      width: 150,
                      child: DropdownButtonFormField<String>(
                        initialValue: _activeFilter,
                        decoration: const InputDecoration(labelText: 'Status'),
                        items: const [
                          DropdownMenuItem(value: '', child: Text('Any status')),
                          DropdownMenuItem(value: 'true', child: Text('Active')),
                          DropdownMenuItem(value: 'false', child: Text('Inactive')),
                        ],
                        onChanged: (v) {
                          setState(() => _activeFilter = v ?? '');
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
                else if (_users.isEmpty)
                  const EmptyState(title: 'No users found', subtitle: 'Try adjusting filters or create a new account.')
                else ...[
                  SingleChildScrollView(
                    scrollDirection: Axis.horizontal,
                    child: DataTable(
                      headingRowHeight: 42,
                      dataRowMinHeight: 50,
                      columns: const [
                        DataColumn(label: Text('NAME')),
                        DataColumn(label: Text('EMAIL')),
                        DataColumn(label: Text('ROLE(S)')),
                        DataColumn(label: Text('STATUS')),
                        DataColumn(label: Text('LAST LOGIN')),
                        DataColumn(label: Text('ACTIONS')),
                      ],
                      rows: _users
                          .map(
                            (u) => DataRow(
                              cells: [
                                DataCell(Text(u.fullName, style: const TextStyle(fontWeight: FontWeight.w600))),
                                DataCell(Text(u.email)),
                                DataCell(
                                  Wrap(
                                    spacing: 4,
                                    children: u.roles.map((r) => StatusBadge(label: r, tone: BadgeTone.brand)).toList(),
                                  ),
                                ),
                                DataCell(StatusBadge(label: u.isActive ? 'Active' : 'Deactivated', tone: u.isActive ? BadgeTone.success : BadgeTone.danger)),
                                DataCell(Text(Formatters.formatDateTime(u.lastLoginAt), style: const TextStyle(fontSize: 12))),
                                DataCell(
                                  Row(
                                    mainAxisSize: MainAxisSize.min,
                                    children: [
                                      OutlinedButton(onPressed: () => _openChangeRole(u), child: const Text('Change Role')),
                                      if (u.isActive && u.id != currentUser?.id) ...[
                                        const SizedBox(width: 6),
                                        OutlinedButton(
                                          style: OutlinedButton.styleFrom(foregroundColor: AppColors.warning),
                                          onPressed: () => _deactivate(u),
                                          child: const Text('Deactivate'),
                                        ),
                                      ],
                                      if (isExactSuper && u.id != currentUser?.id && !u.roles.contains('SUPER_ADMIN')) ...[
                                        const SizedBox(width: 6),
                                        OutlinedButton(
                                          style: OutlinedButton.styleFrom(foregroundColor: AppColors.danger),
                                          onPressed: () => _deletePermanent(u),
                                          child: const Text('Delete'),
                                        ),
                                      ],
                                    ],
                                  ),
                                ),
                              ],
                            ),
                          )
                          .toList(),
                    ),
                  ),
                  if (_meta != null)
                    PaginationBar(meta: _meta!, onPageChanged: _load, unitLabel: 'users'),
                ],
              ],
            ),
          ),
        ),
      ],
    );
  }
}
