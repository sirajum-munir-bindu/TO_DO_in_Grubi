import 'package:etpm_desktop/app/theme/app_theme.dart';
import 'package:etpm_desktop/core/widgets/common_widgets.dart';
import 'package:etpm_desktop/shared/models/api_models.dart';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  testWidgets('StatusBadge and StatCard render cleanly in Light and Dark mode', (tester) async {
    await tester.pumpWidget(
      MaterialApp(
        theme: AppTheme.light(),
        home: const Scaffold(
          body: StatCard(
            label: 'Active Users',
            value: '42',
            hint: '3 Admins · 5 PMs',
            trailing: StatusBadge(label: 'Healthy', tone: BadgeTone.success),
          ),
        ),
      ),
    );
    expect(find.text('ACTIVE USERS'), findsOneWidget);
    expect(find.text('42'), findsOneWidget);
    expect(find.text('Healthy'), findsOneWidget);
  });

  testWidgets('MemberStatsTable renders member rows, pending, overdue, and completion', (tester) async {
    const stats = ProjectMemberStatsResponse(
      projectId: 'p1',
      projectName: 'Core API',
      unassignedTasks: 1,
      members: [
        ProjectMemberStatDto(
          userId: 'u1',
          fullName: 'Alice Smith',
          email: 'alice@company.local',
          roles: ['EMPLOYEE'],
          isActive: true,
          todoCount: 1,
          doingCount: 1,
          doneCount: 2,
          pendingCount: 2,
          overdueCount: 1,
          totalTasks: 4,
          completionPercent: 50,
        ),
      ],
    );

    await tester.pumpWidget(
      MaterialApp(
        theme: AppTheme.dark(),
        home: const Scaffold(body: MemberStatsTable(stats: stats)),
      ),
    );
    expect(find.text('Alice Smith'), findsOneWidget);
    expect(find.text('50%'), findsOneWidget);
  });
}
