import 'dart:io';

import 'package:file_selector/file_selector.dart';

class CsvExporter {
  static String escapeCell(Object? value) {
    final s = value?.toString() ?? '';
    if (s.contains(',') || s.contains('"') || s.contains('\n') || s.contains('\r')) {
      return '"${s.replaceAll('"', '""')}"';
    }
    return s;
  }

  static String buildCsv(List<String> headers, List<List<Object?>> rows) {
    final sb = StringBuffer();
    sb.writeln(headers.map(escapeCell).join(','));
    for (final row in rows) {
      sb.writeln(row.map(escapeCell).join(','));
    }
    return sb.toString();
  }

  /// Opens the native desktop Save dialog and writes the CSV file.
  /// Returns the saved path, or null if the user cancelled.
  static Future<String?> saveCsv({
    required String suggestedName,
    required List<String> headers,
    required List<List<Object?>> rows,
  }) async {
    final location = await getSaveLocation(
      suggestedName: suggestedName.endsWith('.csv') ? suggestedName : '$suggestedName.csv',
      acceptedTypeGroups: const [
        XTypeGroup(label: 'CSV Files', extensions: ['csv']),
      ],
    );
    if (location == null) return null;
    final csv = buildCsv(headers, rows);
    final file = File(location.path);
    await file.writeAsString(csv);
    return file.path;
  }
}
