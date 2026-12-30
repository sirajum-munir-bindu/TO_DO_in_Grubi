import 'package:intl/intl.dart';

class Formatters {
  static final DateFormat _shortDate = DateFormat('MMM d, y');
  static final DateFormat _shortDateNoYear = DateFormat('MMM d');
  static final DateFormat _shortDateTime = DateFormat('MMM d, y · HH:mm');

  static String formatRole(String role) {
    return role
        .replaceAll('_', ' ')
        .split(' ')
        .where((s) => s.isNotEmpty)
        .map((w) => w[0].toUpperCase() + w.substring(1).toLowerCase())
        .join(' ');
  }

  static String formatApproval(String status) {
    return switch (status) {
      'PENDING_APPROVAL' => 'Pending Approval',
      'APPROVED' => 'Approved',
      'REJECTED' => 'Rejected',
      _ => status,
    };
  }

  static String initials(String name) {
    final parts = name.trim().split(RegExp(r'\s+')).where((s) => s.isNotEmpty).take(2).toList();
    if (parts.isEmpty) return 'U';
    return parts.map((s) => s[0].toUpperCase()).join();
  }

  static String formatDate(String? raw, {bool includeYear = true}) {
    if (raw == null || raw.isEmpty) return '—';
    final parsed = DateTime.tryParse(raw);
    if (parsed == null) return raw;
    return includeYear ? _shortDate.format(parsed.toLocal()) : _shortDateNoYear.format(parsed.toLocal());
  }

  static String formatDateTime(String? raw) {
    if (raw == null || raw.isEmpty) return 'Never';
    final parsed = DateTime.tryParse(raw);
    if (parsed == null) return raw;
    return _shortDateTime.format(parsed.toLocal());
  }

  static bool isValidEmail(String raw) {
    final email = raw.trim();
    return RegExp(r'^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$').hasMatch(email);
  }

  static String? validatePasswordPolicy(String raw) {
    if (raw.length < 10) return 'Minimum 10 characters required.';
    if (!RegExp(r'[A-Z]').hasMatch(raw)) return 'Include at least one uppercase letter.';
    if (!RegExp(r'[a-z]').hasMatch(raw)) return 'Include at least one lowercase letter.';
    if (!RegExp(r'[0-9]').hasMatch(raw)) return 'Include at least one digit.';
    return null;
  }
}
