import 'package:flutter_secure_storage/flutter_secure_storage.dart';

class TokenStorage {
  static const String _refreshCookieKey = 'etpm_refresh_token';
  static const String _accessTokenKey = 'etpm_access_token';

  final FlutterSecureStorage _storage;

  // In-memory cache for fast synchronous access on interceptors
  String? _accessToken;
  String? _refreshCookie;

  TokenStorage({FlutterSecureStorage? storage})
      : _storage = storage ??
            const FlutterSecureStorage(
              aOptions: AndroidOptions(),
              lOptions: LinuxOptions(),
              wOptions: WindowsOptions(),
              mOptions: MacOsOptions(),
            );

  String? get accessToken => _accessToken;
  String? get refreshCookie => _refreshCookie;

  Future<void> hydrate() async {
    try {
      _refreshCookie = await _storage.read(key: _refreshCookieKey);
      _accessToken = await _storage.read(key: _accessTokenKey);
    } catch (_) {
      // Fallback safely to in-memory only if OS keyring is locked/unavailable
    }
  }

  Future<void> saveAccessToken(String? token) async {
    _accessToken = token;
    try {
      if (token == null || token.isEmpty) {
        await _storage.delete(key: _accessTokenKey);
      } else {
        await _storage.write(key: _accessTokenKey, value: token);
      }
    } catch (_) {}
  }

  Future<void> saveRefreshCookie(String? value) async {
    _refreshCookie = value;
    try {
      if (value == null || value.isEmpty) {
        await _storage.delete(key: _refreshCookieKey);
      } else {
        await _storage.write(key: _refreshCookieKey, value: value);
      }
    } catch (_) {}
  }

  Future<void> clearAll() async {
    _accessToken = null;
    _refreshCookie = null;
    try {
      await _storage.delete(key: _accessTokenKey);
      await _storage.delete(key: _refreshCookieKey);
    } catch (_) {}
  }
}
