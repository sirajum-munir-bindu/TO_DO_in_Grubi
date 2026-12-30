import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../app/theme/app_theme.dart';
import '../../core/errors/api_exception.dart';
import '../../core/repositories/etpm_repositories.dart';
import '../../core/widgets/common_widgets.dart';
import '../../shared/models/api_models.dart';

class RolesScreen extends ConsumerStatefulWidget {
  const RolesScreen({super.key});

  @override
  ConsumerState<RolesScreen> createState() => _RolesScreenState();
}

class _RolesScreenState extends ConsumerState<RolesScreen> {
  List<RoleDto> _roles = [];
  List<PermissionDto> _permissions = [];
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
      final results = await Future.wait([
        ref.read(roleRepositoryProvider).list(),
        ref.read(roleRepositoryProvider).listPermissions(),
      ]);
      if (!mounted) return;
      setState(() {
        _roles = results[0] as List<RoleDto>;
        _permissions = results[1] as List<PermissionDto>;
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

  Future<void> _openCreateRole() async {
    final codeCtrl = TextEditingController();
    final nameCtrl = TextEditingController();
    final descCtrl = TextEditingController();
    final selectedPerms = <String>{};
    String? modalError;
    bool saving = false;

    final created = await showDialog<bool>(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setModalState) => AlertDialog(
          title: const Text('Create Custom Role'),
          content: SizedBox(
            width: 560,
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
                  Row(
                    children: [
                      Expanded(child: TextField(controller: codeCtrl, decoration: const InputDecoration(labelText: 'Code *', hintText: 'QA_AUDITOR'))),
                      const SizedBox(width: 12),
                      Expanded(child: TextField(controller: nameCtrl, decoration: const InputDecoration(labelText: 'Name *', hintText: 'QA Auditor'))),
                    ],
                  ),
                  const SizedBox(height: 12),
                  TextField(controller: descCtrl, decoration: const InputDecoration(labelText: 'Description')),
                  const SizedBox(height: 14),
                  Text('Permissions', style: Theme.of(ctx).textTheme.bodySmall?.copyWith(fontWeight: FontWeight.w600)),
                  const SizedBox(height: 8),
                  Wrap(
                    spacing: 6,
                    runSpacing: 6,
                    children: _permissions
                        .map(
                          (p) => FilterChip(
                            label: Text(p.code, style: const TextStyle(fontSize: 11.5)),
                            selected: selectedPerms.contains(p.code),
                            onSelected: (sel) => setModalState(() {
                              if (sel) {
                                selectedPerms.add(p.code);
                              } else {
                                selectedPerms.remove(p.code);
                              }
                            }),
                          ),
                        )
                        .toList(),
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
                      if (codeCtrl.text.trim().isEmpty || nameCtrl.text.trim().isEmpty) {
                        setModalState(() => modalError = 'Code and name are required.');
                        return;
                      }
                      setModalState(() {
                        saving = true;
                        modalError = null;
                      });
                      try {
                        await ref.read(roleRepositoryProvider).create(
                              code: codeCtrl.text.trim(),
                              name: nameCtrl.text.trim(),
                              description: descCtrl.text.trim(),
                              permissionCodes: selectedPerms.toList(),
                            );
                        if (ctx.mounted) Navigator.of(ctx).pop(true);
                      } catch (e) {
                        setModalState(() {
                          saving = false;
                          modalError = extractErrorMessage(e);
                        });
                      }
                    },
              child: const Text('Create Role'),
            ),
          ],
        ),
      ),
    );
    codeCtrl.dispose();
    nameCtrl.dispose();
    descCtrl.dispose();
    if (created == true && mounted) {
      showToast(context, 'Custom role created.');
      await _load();
    }
  }

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        PageHeader(
          title: 'Roles & Permissions',
          subtitle: 'RBAC permission catalog enforced on every backend API endpoint',
          actions: [
            OutlinedButton.icon(onPressed: _load, icon: const Icon(Icons.refresh, size: 16), label: const Text('Refresh')),
            FilledButton.icon(onPressed: _openCreateRole, icon: const Icon(Icons.add, size: 16), label: const Text('New Role')),
          ],
        ),
        if (_loading)
          const Padding(padding: EdgeInsets.all(48), child: Center(child: CircularProgressIndicator()))
        else if (_error != null)
          ErrorBanner(message: _error!, onRetry: _load)
        else ...[
          LayoutBuilder(
            builder: (context, constraints) {
              final cols = constraints.maxWidth >= 900 ? 2 : 1;
              final w = (constraints.maxWidth - (cols - 1) * 16) / cols;
              return Wrap(
                spacing: 16,
                runSpacing: 16,
                children: _roles
                    .map(
                      (r) => SizedBox(
                        width: w,
                        child: Card(
                          child: Padding(
                            padding: const EdgeInsets.all(20),
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Row(
                                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                                  children: [
                                    Text(r.name, style: Theme.of(context).textTheme.titleMedium),
                                    StatusBadge(
                                      label: r.isSystem ? 'System' : 'Custom',
                                      tone: r.isSystem ? BadgeTone.brand : BadgeTone.neutral,
                                    ),
                                  ],
                                ),
                                const SizedBox(height: 6),
                                Text(r.description ?? r.code, style: Theme.of(context).textTheme.bodySmall),
                                const SizedBox(height: 12),
                                Wrap(
                                  spacing: 5,
                                  runSpacing: 5,
                                  children: r.permissions.map((p) => StatusBadge(label: p, tone: BadgeTone.info)).toList(),
                                ),
                              ],
                            ),
                          ),
                        ),
                      ),
                    )
                    .toList(),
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
                  Text('All Permissions (${_permissions.length})', style: Theme.of(context).textTheme.titleMedium),
                  const SizedBox(height: 12),
                  SingleChildScrollView(
                    scrollDirection: Axis.horizontal,
                    child: DataTable(
                      headingRowHeight: 40,
                      columns: const [
                        DataColumn(label: Text('CODE')),
                        DataColumn(label: Text('RESOURCE')),
                        DataColumn(label: Text('ACTION')),
                        DataColumn(label: Text('DESCRIPTION')),
                      ],
                      rows: _permissions
                          .map(
                            (p) => DataRow(
                              cells: [
                                DataCell(SelectableText(p.code, style: const TextStyle(fontFamily: 'monospace', fontWeight: FontWeight.w600, fontSize: 12.5))),
                                DataCell(Text(p.resource)),
                                DataCell(Text(p.action)),
                                DataCell(Text(p.description ?? '')),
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
