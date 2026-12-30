import 'dart:io';

import 'package:etpm_desktop/core/network/api_client.dart';
import 'package:etpm_desktop/core/network/api_endpoints.dart';
import 'package:etpm_desktop/core/repositories/etpm_repositories.dart';
import 'package:etpm_desktop/core/storage/token_storage.dart';
import 'package:etpm_desktop/shared/models/api_models.dart';
import 'package:flutter_test/flutter_test.dart';

class _MemoryTokenStorage extends TokenStorage {
  String? _memAccess;
  String? _memRefresh;

  @override
  String? get accessToken => _memAccess;
  @override
  String? get refreshCookie => _memRefresh;

  @override
  Future<void> hydrate() async {}
  @override
  Future<void> saveAccessToken(String? token) async => _memAccess = token;
  @override
  Future<void> saveRefreshCookie(String? value) async => _memRefresh = value;
  @override
  Future<void> clearAll() async {
    _memAccess = null;
    _memRefresh = null;
  }
}

void main() {
  final liveUrl = Platform.environment['LIVE_API_URL'];

  test(
    'Flutter Dio client + cookie interceptor work live against ETPM backend',
    () async {
      final tokens = _MemoryTokenStorage();
      final client = ApiClient(baseUrl: liveUrl!, tokenStorage: tokens);
      final dashRepo = DashboardRepository(client);
      final roleRepo = RoleRepository(client);
      final projRepo = ProjectRepository(client);
      final sysRepo = SystemRepository(client);

      final health = await dashRepo.healthReady();
      expect(health.isUp, isTrue);
      expect(health.postgresql, 'UP');

      final loginRes = await client.post(
        ApiEndpoints.login,
        data: {
          'email': Platform.environment['LIVE_EMAIL'] ?? 'superadmin@company.local',
          'password': Platform.environment['LIVE_PASSWORD'] ?? 'ChangeMe!SuperAdmin2026',
        },
      ) as Map<String, dynamic>;
      final auth = AuthTokenResponse.fromJson(Map<String, dynamic>.from(loginRes['data'] as Map));
      await tokens.saveAccessToken(auth.accessToken);
      expect(tokens.refreshCookie, isNotNull);
      expect(tokens.refreshCookie!.isNotEmpty, isTrue);

      final saDash = await dashRepo.superAdmin();
      expect(saDash.totalUsers, greaterThanOrEqualTo(1));

      final roles = await roleRepo.list();
      expect(roles.length, greaterThanOrEqualTo(4));

      final projects = await projRepo.list();
      expect(projects.meta.page, 1);

      final settings = await sysRepo.listSettings();
      expect(settings.length, greaterThanOrEqualTo(5));

      await client.post(ApiEndpoints.logout);
    },
    skip: liveUrl == null || liveUrl.isEmpty ? 'Set LIVE_API_URL to run live API verification' : false,
  );
}
