import 'package:flutter/material.dart';

import '../../app/theme/app_theme.dart';
import '../utils/formatters.dart';
import '../../shared/models/api_models.dart';

enum BadgeTone { neutral, info, brand, success, warning, danger }

class StatusBadge extends StatelessWidget {
  final String label;
  final BadgeTone tone;

  const StatusBadge({super.key, required this.label, this.tone = BadgeTone.neutral});

  @override
  Widget build(BuildContext context) {
    final isDark = Theme.of(context).brightness == Brightness.dark;
    final (bg, fg) = switch (tone) {
      BadgeTone.neutral => isDark
          ? (const Color(0xFF1E293B), const Color(0xFFCBD5E1))
          : (const Color(0xFFF1F5F9), const Color(0xFF334155)),
      BadgeTone.info => isDark
          ? (AppColors.infoSoftDark, const Color(0xFF93C5FD))
          : (AppColors.infoSoftLight, const Color(0xFF1D4ED8)),
      BadgeTone.brand => isDark
          ? (AppColors.brandSoftDark, const Color(0xFFC7D2FE))
          : (AppColors.brandSoftLight, const Color(0xFF3730A3)),
      BadgeTone.success => isDark
          ? (AppColors.successSoftDark, const Color(0xFF6EE7B7))
          : (AppColors.successSoftLight, const Color(0xFF047857)),
      BadgeTone.warning => isDark
          ? (AppColors.warningSoftDark, const Color(0xFFFCD34D))
          : (AppColors.warningSoftLight, const Color(0xFFB45309)),
      BadgeTone.danger => isDark
          ? (AppColors.dangerSoftDark, const Color(0xFFFCA5A5))
          : (AppColors.dangerSoftLight, const Color(0xFFB91C1C)),
    };

    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 3),
      decoration: BoxDecoration(
        color: bg,
        borderRadius: BorderRadius.circular(999),
      ),
      child: Text(
        label,
        style: TextStyle(fontSize: 11, fontWeight: FontWeight.w600, color: fg),
      ),
    );
  }
}

BadgeTone approvalTone(String status) => switch (status) {
      'APPROVED' => BadgeTone.success,
      'PENDING_APPROVAL' => BadgeTone.warning,
      'REJECTED' => BadgeTone.danger,
      _ => BadgeTone.neutral,
    };

BadgeTone priorityTone(String priority) => switch (priority) {
      'URGENT' => BadgeTone.danger,
      'HIGH' => BadgeTone.warning,
      'MEDIUM' => BadgeTone.info,
      _ => BadgeTone.neutral,
    };

class StatCard extends StatelessWidget {
  final String label;
  final String value;
  final String hint;
  final IconData? icon;
  final Color? accentColor;
  final Widget? trailing;

  const StatCard({
    super.key,
    required this.label,
    required this.value,
    required this.hint,
    this.icon,
    this.accentColor,
    this.trailing,
  });

  @override
  Widget build(BuildContext context) {
    final color = accentColor ?? Theme.of(context).colorScheme.primary;
    final muted = Theme.of(context).textTheme.bodySmall?.color;
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(18),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          mainAxisSize: MainAxisSize.min,
          children: [
            Row(
              children: [
                Expanded(
                  child: Text(
                    label.toUpperCase(),
                    style: TextStyle(
                      fontSize: 11,
                      fontWeight: FontWeight.w700,
                      letterSpacing: 0.6,
                      color: muted,
                    ),
                  ),
                ),
                if (trailing != null)
                  trailing!
                else if (icon != null)
                  Container(
                    padding: const EdgeInsets.all(7),
                    decoration: BoxDecoration(
                      color: color.withValues(alpha: 0.12),
                      borderRadius: BorderRadius.circular(8),
                    ),
                    child: Icon(icon, size: 16, color: color),
                  ),
              ],
            ),
            const SizedBox(height: 10),
            Text(
              value,
              style: const TextStyle(fontSize: 28, fontWeight: FontWeight.w700, letterSpacing: -0.6),
            ),
            const SizedBox(height: 4),
            Text(hint, style: TextStyle(fontSize: 12, color: muted)),
          ],
        ),
      ),
    );
  }
}

class PageHeader extends StatelessWidget {
  final String title;
  final String subtitle;
  final List<Widget> actions;
  final Widget? breadcrumb;

  const PageHeader({
    super.key,
    required this.title,
    required this.subtitle,
    this.actions = const [],
    this.breadcrumb,
  });

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 20),
      child: Wrap(
        alignment: WrapAlignment.spaceBetween,
        crossAxisAlignment: WrapCrossAlignment.center,
        runSpacing: 12,
        spacing: 12,
        children: [
          Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            mainAxisSize: MainAxisSize.min,
            children: [
              if (breadcrumb != null) ...[breadcrumb!, const SizedBox(height: 4)],
              Text(title, style: Theme.of(context).textTheme.headlineSmall),
              const SizedBox(height: 2),
              Text(subtitle, style: Theme.of(context).textTheme.bodySmall?.copyWith(fontSize: 13)),
            ],
          ),
          if (actions.isNotEmpty)
            Wrap(
              spacing: 8,
              runSpacing: 8,
              crossAxisAlignment: WrapCrossAlignment.center,
              children: actions,
            ),
        ],
      ),
    );
  }
}

class ProgressBar extends StatelessWidget {
  final int percent;
  final double height;

  const ProgressBar({super.key, required this.percent, this.height = 7});

  @override
  Widget build(BuildContext context) {
    final clamped = percent.clamp(0, 100) / 100.0;
    final trackColor = Theme.of(context).brightness == Brightness.dark
        ? const Color(0xFF334155)
        : const Color(0xFFE2E8F0);
    return ClipRRect(
      borderRadius: BorderRadius.circular(999),
      child: LinearProgressIndicator(
        value: clamped,
        minHeight: height,
        backgroundColor: trackColor,
        valueColor: AlwaysStoppedAnimation<Color>(Theme.of(context).colorScheme.primary),
      ),
    );
  }
}

class EmptyState extends StatelessWidget {
  final IconData icon;
  final String title;
  final String subtitle;
  final Widget? action;

  const EmptyState({
    super.key,
    this.icon = Icons.inbox_outlined,
    required this.title,
    required this.subtitle,
    this.action,
  });

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 42, horizontal: 16),
      child: Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(icon, size: 38, color: Theme.of(context).textTheme.bodySmall?.color),
            const SizedBox(height: 10),
            Text(title, style: Theme.of(context).textTheme.titleMedium),
            const SizedBox(height: 4),
            Text(subtitle, style: Theme.of(context).textTheme.bodySmall, textAlign: TextAlign.center),
            if (action != null) ...[const SizedBox(height: 14), action!],
          ],
        ),
      ),
    );
  }
}

class ErrorBanner extends StatelessWidget {
  final String message;
  final VoidCallback? onRetry;

  const ErrorBanner({super.key, required this.message, this.onRetry});

  @override
  Widget build(BuildContext context) {
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(20),
        child: Row(
          children: [
            const Icon(Icons.error_outline, color: AppColors.danger),
            const SizedBox(width: 12),
            Expanded(child: Text(message)),
            if (onRetry != null) ...[
              const SizedBox(width: 12),
              OutlinedButton.icon(
                onPressed: onRetry,
                icon: const Icon(Icons.refresh, size: 16),
                label: const Text('Retry'),
              ),
            ],
          ],
        ),
      ),
    );
  }
}

class PaginationBar extends StatelessWidget {
  final PaginationMeta meta;
  final ValueChanged<int> onPageChanged;
  final String unitLabel;

  const PaginationBar({
    super.key,
    required this.meta,
    required this.onPageChanged,
    this.unitLabel = 'items',
  });

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.only(top: 14),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.spaceBetween,
        children: [
          Text(
            'Page ${meta.page} of ${meta.totalPages} (${meta.total} $unitLabel)',
            style: Theme.of(context).textTheme.bodySmall,
          ),
          Row(
            children: [
              OutlinedButton(
                onPressed: meta.page > 1 ? () => onPageChanged(meta.page - 1) : null,
                child: const Text('Prev'),
              ),
              const SizedBox(width: 8),
              OutlinedButton(
                onPressed: meta.page < meta.totalPages ? () => onPageChanged(meta.page + 1) : null,
                child: const Text('Next'),
              ),
            ],
          ),
        ],
      ),
    );
  }
}

Future<bool> showConfirmDialog(
  BuildContext context, {
  required String title,
  required String message,
  String confirmLabel = 'Confirm',
  bool destructive = false,
}) async {
  final result = await showDialog<bool>(
    context: context,
    builder: (ctx) => AlertDialog(
      title: Text(title),
      content: ConstrainedBox(
        constraints: const BoxConstraints(maxWidth: 420),
        child: Text(message),
      ),
      actions: [
        TextButton(onPressed: () => Navigator.of(ctx).pop(false), child: const Text('Cancel')),
        FilledButton(
          style: destructive ? FilledButton.styleFrom(backgroundColor: AppColors.danger) : null,
          onPressed: () => Navigator.of(ctx).pop(true),
          child: Text(confirmLabel),
        ),
      ],
    ),
  );
  return result ?? false;
}

void showToast(BuildContext context, String message, {bool isError = false}) {
  final messenger = ScaffoldMessenger.maybeOf(context);
  if (messenger == null) return;
  messenger.hideCurrentSnackBar();
  messenger.showSnackBar(
    SnackBar(
      behavior: SnackBarBehavior.floating,
      width: 420,
      backgroundColor: isError ? AppColors.danger : AppColors.success,
      content: Row(
        children: [
          Icon(isError ? Icons.error_outline : Icons.check_circle_outline, color: Colors.white, size: 18),
          const SizedBox(width: 10),
          Expanded(child: Text(message, style: const TextStyle(color: Colors.white))),
        ],
      ),
    ),
  );
}

class MemberStatsTable extends StatelessWidget {
  final ProjectMemberStatsResponse stats;

  const MemberStatsTable({super.key, required this.stats});

  @override
  Widget build(BuildContext context) {
    if (stats.members.isEmpty) {
      return const EmptyState(
        icon: Icons.group_outlined,
        title: 'No team members assigned',
        subtitle: 'Add members to this project to view task statistics.',
      );
    }
    return SingleChildScrollView(
      scrollDirection: Axis.horizontal,
      child: DataTable(
        headingRowHeight: 40,
        dataRowMinHeight: 48,
        columns: const [
          DataColumn(label: Text('MEMBER')),
          DataColumn(label: Text('ROLES')),
          DataColumn(label: Text('TO DO'), numeric: true),
          DataColumn(label: Text('DOING'), numeric: true),
          DataColumn(label: Text('DONE'), numeric: true),
          DataColumn(label: Text('PENDING'), numeric: true),
          DataColumn(label: Text('OVERDUE'), numeric: true),
          DataColumn(label: Text('COMPLETION')),
        ],
        rows: stats.members
            .map(
              (m) => DataRow(
                cells: [
                  DataCell(
                    Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      mainAxisAlignment: MainAxisAlignment.center,
                      children: [
                        Text(m.fullName, style: const TextStyle(fontWeight: FontWeight.w600)),
                        Text(m.email, style: Theme.of(context).textTheme.bodySmall),
                      ],
                    ),
                  ),
                  DataCell(Text(m.roles.map(Formatters.formatRole).join(', '))),
                  DataCell(Text('${m.todoCount}')),
                  DataCell(Text('${m.doingCount}')),
                  DataCell(Text('${m.doneCount}')),
                  DataCell(
                    StatusBadge(
                      label: '${m.pendingCount}',
                      tone: m.pendingCount > 0 ? BadgeTone.warning : BadgeTone.success,
                    ),
                  ),
                  DataCell(
                    StatusBadge(
                      label: '${m.overdueCount}',
                      tone: m.overdueCount > 0 ? BadgeTone.danger : BadgeTone.neutral,
                    ),
                  ),
                  DataCell(
                    SizedBox(
                      width: 120,
                      child: Row(
                        children: [
                          Expanded(child: ProgressBar(percent: m.completionPercent)),
                          const SizedBox(width: 8),
                          Text('${m.completionPercent}%', style: const TextStyle(fontSize: 12)),
                        ],
                      ),
                    ),
                  ),
                ],
              ),
            )
            .toList(),
      ),
    );
  }
}
