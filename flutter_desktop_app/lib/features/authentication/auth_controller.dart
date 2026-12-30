import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/network/api_client.dart';
import '../../core/network/api_endpoints.dart';
import '../../core/providers.dart';
import '../../core/storage/preferences_storage.dart';
import '../../core/storage/token_storage.dart';
import '../../shared/models/api_models.dart';

class AuthState {
  final UserDto? user;
  final bool initialized;
  final bool loading;

  const AuthState({
    this.user,
    this.initialized = false,
    this.loading = false,
  });

  bool get isAuthenticated => user != null;

  AuthState copyWith({
    UserDto? user,
    bool clearUser = false,
    bool? initialized,
    bool? loading,
  }) =>
      AuthState(
        user: clearUser ? null : (user ?? this.user),
        initialized: initialized ?? this.initialized,
        loading: loading ?? this.loading,
      );
}

class AuthController extends StateNotifier<AuthState> {
  final ApiClient _client;
  final TokenStorage _tokens;
  final PreferencesStorage _prefs;

  AuthController(this._client, this._tokens, this._prefs) : super(const AuthState());

  Future<void> bootstrapSession() async {
    if (state.initialized) return;
    await _tokens.hydrate();

    // Try refreshing session if a secure refresh cookie was persisted
    if (_tokens.refreshCookie != null && _tokens.refreshCookie!.isNotEmpty) {
      try {
        final res = await _client.post(ApiEndpoints.refresh) as Map<String, dynamic>;
        final auth = AuthTokenResponse.fromJson(Map<String, dynamic>.from(res['data'] as Map));
        await _tokens.saveAccessToken(auth.accessToken);
        state = AuthState(user: auth.user, initialized: true);
        return;
      } catch (_) {
        await _tokens.clearAll();
      }
    }

    state = const AuthState(user: null, initialized: true);
  }

  Future<UserDto> login({
    required String email,
    required String password,
    bool rememberEmail = true,
  }) async {
    state = state.copyWith(loading: true);
    try {
      final res = await _client.post(
        ApiEndpoints.login,
        data: {'email': email.trim(), 'password': password},
      ) as Map<String, dynamic>;
      final auth = AuthTokenResponse.fromJson(Map<String, dynamic>.from(res['data'] as Map));
      await _tokens.saveAccessToken(auth.accessToken);
      await _prefs.setRememberedEmail(rememberEmail ? email.trim() : null);
      state = AuthState(user: auth.user, initialized: true, loading: false);
      return auth.user;
    } catch (_) {
      state = state.copyWith(loading: false);
      rethrow;
    }
  }

  Future<void> logout() async {
    try {
      await _client.post(ApiEndpoints.logout);
    } catch (_) {
      // Clear local session even if server is unreachable
    } finally {
      await _tokens.clearAll();
      state = const AuthState(user: null, initialized: true, loading: false);
    }
  }

  Future<void> forceClearSession() async {
    await _tokens.clearAll();
    state = const AuthState(user: null, initialized: true, loading: false);
  }
}

final authControllerProvider = StateNotifierProvider<AuthController, AuthState>((ref) {
  final client = ref.watch(apiClientProvider);
  final tokens = ref.watch(tokenStorageProvider);
  final prefs = ref.watch(preferencesStorageProvider);
  return AuthController(client, tokens, prefs);
});
