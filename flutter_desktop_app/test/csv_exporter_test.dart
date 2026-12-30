import 'package:etpm_desktop/core/utils/csv_exporter.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  test('CsvExporter escapes commas, quotes, and newlines properly', () {
    final csv = CsvExporter.buildCsv(
      ['Name', 'Note'],
      [
        ['Alpha', 'Plain text'],
        ['Beta, Inc.', 'Said "hello"\nworld'],
      ],
    );
    expect(csv, contains('Name,Note'));
    expect(csv, contains('Alpha,Plain text'));
    expect(csv, contains('"Beta, Inc.","Said ""hello""\nworld"'));
  });
}
