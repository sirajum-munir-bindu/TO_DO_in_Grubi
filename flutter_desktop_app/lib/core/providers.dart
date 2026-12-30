import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'network/api_client.dart';
import 'storage/preferences_storage.dart';
import 'storage/token_storage.dart';

final preferencesStorageProvider = Provider<PreferencesStorage>((ref) {
  throw UnimplementedError('preferencesStorageProvider must be overridden in main()');
});

final tokenStorageProvider = Provider<TokenStorage>((ref) => TokenStorage());

final apiBaseUrlProvider = StateNotifierProvider<ApiBaseUrlNotifier, String>((ref) {
  final prefs = ref.watch(preferencesStorageProvider);
  return ApiBaseUrlNotifier(prefs);
});

class ApiBaseUrlNotifier extends StateNotifier<String> {
  final PreferencesStorage _prefs;

  ApiBaseUrlNotifier(this._prefs) : super(_prefs.apiBaseUrl);

  Future<void> setUrl(String url) async {
    await _prefs.setApiBaseUrl(url);
    state = _prefs.apiBaseUrl;
  }
}

final themeModeProvider = StateNotifierProvider<ThemeModeNotifier, ThemeMode>((ref) {
  final prefs = ref.watch(preferencesStorageProvider);
  return ThemeModeNotifier(prefs);
});

class ThemeModeNotifier extends StateNotifier<ThemeMode> {
  final PreferencesStorage _prefs;

  ThemeModeNotifier(this._prefs) : super(_prefs.themeMode);

  Future<void> toggle() async {
    final next = state == ThemeMode.dark ? ThemeMode.light : ThemeMode.dark;
    await _prefs.setThemeMode(next);
    state = next;
  }

  Future<void> setMode(ThemeMode mode) async {
    await _prefs.setThemeMode(mode);
    state = mode;
  }
}

final apiClientProvider = Provider<ApiClient>((ref) {
  final baseUrl = ref.watch(apiBaseUrlProvider);
  final tokenStorage = ref.watch(tokenStorageProvider);
  return ApiClient(baseUrl: baseUrl, tokenStorage: tokenStorage);
});
