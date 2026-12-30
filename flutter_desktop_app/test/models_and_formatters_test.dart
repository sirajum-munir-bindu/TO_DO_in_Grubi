import 'package:etpm_desktop/core/utils/formatters.dart';
import 'package:etpm_desktop/shared/models/api_models.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  group('UserDto RBAC helpers', () {
    test('SUPER_ADMIN has all roles and permissions and routes to super-admin dashboard', () {
      const user = UserDto(
        id: 'u1',
        email: 'sa@company.local',
        fullName: 'System Super Admin',
        isActive: true,
        roles: ['SUPER_ADMIN'],
        permissions: [],
        createdAt: '2026-01-01T00:00:00Z',
        updatedAt: '2026-01-01T00:00:00Z',
      );
      expect(user.isSuperAdmin, isTrue);
      expect(user.hasRole('ADMIN'), isTrue);
      expect(user.hasPermission('audit:read'), isTrue);
      expect(user.defaultDashboardRoute, '/dashboard/super-admin');
    });

    test('EMPLOYEE only has explicitly granted permissions and routes to employee dashboard', () {
      const user = UserDto(
        id: 'u2',
        email: 'emp@company.local',
        fullName: 'Alice Doe',
        isActive: true,
        roles: ['EMPLOYEE'],
        permissions: ['projects:read_assigned', 'tasks:read', 'tasks:update_status'],
        createdAt: '2026-01-01T00:00:00Z',
        updatedAt: '2026-01-01T00:00:00Z',
      );
      expect(user.hasPermission('tasks:update_status'), isTrue);
      expect(user.hasPermission('users:read_all'), isFalse);
      expect(user.hasRole('ADMIN'), isFalse);
      expect(user.defaultDashboardRoute, '/dashboard/employee');
    });
  });

  group('DTO parsing', () {
    test('ProjectDto parses taskCounts and progressPercent accurately', () {
      final p = ProjectDto.fromJson({
        'id': 'p1',
        'name': 'Migration',
        'description': 'Flutter app',
        'status': 'ACTIVE',
        'approvalStatus': 'APPROVED',
        'createdBy': 'u1',
        'memberCount': 3,
        'taskCounts': {'todo': 1, 'doing': 1, 'done': 2, 'total': 4},
        'progressPercent': 50,
        'createdAt': '2026-01-01T00:00:00Z',
        'updatedAt': '2026-01-02T00:00:00Z',
      });
      expect(p.taskCounts.total, 4);
      expect(p.progressPercent, 50);
      expect(p.approvalStatus, 'APPROVED');
    });

    test('HealthStatusDto parses PostgreSQL and Valkey checks', () {
      final h = HealthStatusDto.fromJson({
        'status': 'UP',
        'checks': {'postgresql': 'UP', 'valkey': 'UP'},
      });
      expect(h.isUp, isTrue);
      expect(h.postgresql, 'UP');
      expect(h.valkey, 'UP');
    });
  });

  group('Formatters & validation', () {
    test('initials, role formatting, and approval labels', () {
      expect(Formatters.initials('System Super Admin'), 'SS');
      expect(Formatters.formatRole('PROJECT_MANAGER'), 'Project Manager');
      expect(Formatters.formatApproval('PENDING_APPROVAL'), 'Pending Approval');
    });

    test('email and password policy validation', () {
      expect(Formatters.isValidEmail('alice@company.com'), isTrue);
      expect(Formatters.isValidEmail('invalid-email'), isFalse);
      expect(Formatters.validatePasswordPolicy('StrongPass123!'), isNull);
      expect(Formatters.validatePasswordPolicy('short1A'), isNotNull);
      expect(Formatters.validatePasswordPolicy('alllowercase123'), isNotNull);
      expect(Formatters.validatePasswordPolicy('NoDigitsAtAll!'), isNotNull);
    });
  });
}
