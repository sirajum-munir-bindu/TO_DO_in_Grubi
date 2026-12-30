import 'dart:convert';

import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/errors/api_exception.dart';
import '../../core/repositories/etpm_repositories.dart';
import '../../core/utils/csv_exporter.dart';
import '../../core/utils/formatters.dart';
import '../../core/widgets/common_widgets.dart';
import '../../shared/models/api_models.dart';

class SystemScreen extends ConsumerStatefulWidget {
  const SystemScreen({super.key});

  @override
  ConsumerState<SystemScreen> createState() => _SystemScreenState();
}

class _SystemScreenState extends ConsumerState<SystemScreen> {
  final _actionFilterCtrl = TextEditingController();
  final Map<String, TextEditingController> _settingCtrls = {};
  List<SystemSettingDto> _settings = [];
  List<AuditLogDto> _logs = [];
  PaginationMeta? _meta;
  bool _loading = true;
  String? _error;

  @override
  void initState() {
    super.initState();
    _loadAll();
  }

  @override
  void dispose() {
    _actionFilterCtrl.dispose();
    for (final c in _settingCtrls.values) {
      c.dispose();
    }
    super.dispose();
  }

  Future<void> _loadAll() async {
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      final settings = await ref.read(systemRepositoryProvider).listSettings();
      for (final s in settings) {
        final ctrl = _settingCtrls.putIfAbsent(s.key, () => TextEditingController());
        ctrl.text = s.value;
      }
      if (!mounted) return;
      setState(() {
        _settings = settings;
        _loading = false;
      });
      await _loadLogs(1);
    } catch (e) {
      if (!mounted) return;
      setState(() {
        _error = extractErrorMessage(e);
        _loading = false;
      });
    }
  }

  Future<void> _loadLogs(int page) async {
    try {
      final res = await ref.read(systemRepositoryProvider).auditLogs(
            page: page,
            pageSize: 20,
            action: _actionFilterCtrl.text,
          );
      if (!mounted) return;
      setState(() {
        _logs = res.data;
        _meta = res.meta;
      });
    } catch (e) {
      if (mounted) showToast(context, extractErrorMessage(e), isError: true);
    }
  }

  Future<void> _saveSetting(String key) async {
    final val = _settingCtrls[key]?.text.trim() ?? '';
    try {
      await ref.read(systemRepositoryProvider).updateSetting(key, val);
      if (!mounted) return;
      showToast(context, 'Saved setting "$key".');
    } catch (e) {
      if (mounted) showToast(context, extractErrorMessage(e), isError: true);
    }
  }

  Future<void> _exportLogsCsv() async {
    try {
      final path = await CsvExporter.saveCsv(
        suggestedName: 'etpm-audit-logs.csv',
        headers: ['Time', 'Action', 'Actor', 'Entity Type', 'Entity ID', 'IP Address', 'Metadata'],
        rows: _logs
            .map((l) => [
                  l.createdAt,
                  l.action,
                  l.actorEmail ?? 'System',
                  l.entityType,
                  l.entityId ?? '',
                  l.ipAddress ?? '',
                  jsonEncode(l.metadata),
                ])
            .toList(),
      );
      if (path != null && mounted) showToast(context, 'Exported audit logs to $path');
    } catch (e) {
      if (mounted) showToast(context, extractErrorMessage(e, 'CSV export failed.'), isError: true);
    }
  }

  void _showMetadata(AuditLogDto log) {
    final pretty = const JsonEncoder.withIndent('  ').convert(log.metadata);
    showDialog<void>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: Text(log.action),
        content: SizedBox(
          width: 480,
          child: SelectableText(
            pretty,
            style: const TextStyle(fontFamily: 'monospace', fontSize: 12.5),
          ),
        ),
        actions: [TextButton(onPressed: () => Navigator.of(ctx).pop(), child: const Text('Close'))],
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        PageHeader(
          title: 'Audit Logs & System Settings',
          subtitle: 'Security trail and organization-wide configuration',
          actions: [
            OutlinedButton.icon(onPressed: _logs.isEmpty ? null : _exportLogsCsv, icon: const Icon(Icons.download_outlined, size: 16), label: const Text('Export Logs CSV')),
            OutlinedButton.icon(onPressed: _loadAll, icon: const Icon(Icons.refresh, size: 16), label: const Text('Refresh')),
          ],
        ),
        if (_loading)
          const Padding(padding: EdgeInsets.all(48), child: Center(child: CircularProgressIndicator()))
        else if (_error != null)
          ErrorBanner(message: _error!, onRetry: _loadAll)
        else ...[
          Card(
            child: Padding(
              padding: const EdgeInsets.all(20),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text('System Settings', style: Theme.of(context).textTheme.titleMedium),
                  const SizedBox(height: 12),
                  SingleChildScrollView(
                    scrollDirection: Axis.horizontal,
                    child: DataTable(
                      headingRowHeight: 40,
                      dataRowMinHeight: 56,
                      columns: const [
                        DataColumn(label: Text('KEY')),
                        DataColumn(label: Text('DESCRIPTION')),
                        DataColumn(label: Text('VALUE')),
                        DataColumn(label: Text('ACTION')),
                      ],
                      rows: _settings
                          .map(
                            (s) => DataRow(
                              cells: [
                                DataCell(SelectableText(s.key, style: const TextStyle(fontFamily: 'monospace', fontWeight: FontWeight.w600, fontSize: 12))),
                                DataCell(Text(s.description ?? '')),
                                DataCell(
                                  SizedBox(
                                    width: 240,
                                    child: TextField(controller: _settingCtrls[s.key]),
                                  ),
                                ),
                                DataCell(FilledButton(onPressed: () => _saveSetting(s.key), child: const Text('Save'))),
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
          const SizedBox(height: 20),
          Card(
            child: Padding(
              padding: const EdgeInsets.all(20),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  Wrap(
                    alignment: WrapAlignment.spaceBetween,
                    crossAxisAlignment: WrapCrossAlignment.center,
                    spacing: 12,
                    runSpacing: 12,
                    children: [
                      Text('Audit Logs', style: Theme.of(context).textTheme.titleMedium),
                      Row(
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          SizedBox(
                            width: 220,
                            child: TextField(
                              controller: _actionFilterCtrl,
                              onSubmitted: (_) => _loadLogs(1),
                              decoration: const InputDecoration(hintText: 'Filter by action...', prefixIcon: Icon(Icons.search, size: 18)),
                            ),
                          ),
                          const SizedBox(width: 8),
                          OutlinedButton(onPressed: () => _loadLogs(1), child: const Text('Search')),
                        ],
                      ),
                    ],
                  ),
                  const SizedBox(height: 14),
                  if (_logs.isEmpty)
                    const EmptyState(title: 'No matching audit entries', subtitle: 'Try clearing the action filter.')
                  else ...[
                    SingleChildScrollView(
                      scrollDirection: Axis.horizontal,
                      child: DataTable(
                        headingRowHeight: 40,
                        columns: const [
                          DataColumn(label: Text('TIME')),
                          DataColumn(label: Text('ACTION')),
                          DataColumn(label: Text('ACTOR')),
                          DataColumn(label: Text('ENTITY')),
                          DataColumn(label: Text('IP')),
                          DataColumn(label: Text('DETAILS')),
                        ],
                        rows: _logs
                            .map(
                              (l) => DataRow(
                                cells: [
                                  DataCell(Text(Formatters.formatDateTime(l.createdAt), style: const TextStyle(fontSize: 12))),
                                  DataCell(StatusBadge(label: l.action, tone: BadgeTone.info)),
                                  DataCell(Text(l.actorEmail ?? 'System')),
                                  DataCell(Text(l.entityType)),
                                  DataCell(Text(l.ipAddress ?? '—')),
                                  DataCell(
                                    TextButton(onPressed: () => _showMetadata(l), child: const Text('JSON')),
                                  ),
                                ],
                              ),
                            )
                            .toList(),
                      ),
                    ),
                    if (_meta != null)
                      PaginationBar(meta: _meta!, onPageChanged: _loadLogs, unitLabel: 'events'),
                  ],
                ],
              ),
            ),
          ),
        ],
      ],
    );
  }
}
