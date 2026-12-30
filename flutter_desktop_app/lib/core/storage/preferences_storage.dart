import 'package:flutter/material.dart';
import 'package:shared_preferences/shared_preferences.dart';

import '../config/app_config.dart';

class PreferencesStorage {
  static const String _themeModeKey = 'etpm_theme_mode';
  static const String _apiBaseUrlKey = 'etpm_api_base_url';
  static const String _rememberedEmailKey = 'etpm_remembered_email';

  final SharedPreferences _prefs;

  PreferencesStorage(this._prefs);

  ThemeMode get themeMode {
    final raw = _prefs.getString(_themeModeKey);
    return switch (raw) {
      'dark' => ThemeMode.dark,
      'light' => ThemeMode.light,
      _ => ThemeMode.light,
    };
  }

  Future<void> setThemeMode(ThemeMode mode) async {
    await _prefs.setString(_themeModeKey, mode == ThemeMode.dark ? 'dark' : 'light');
  }

  String get apiBaseUrl {
    final raw = _prefs.getString(_apiBaseUrlKey);
    if (raw == null || raw.trim().isEmpty) return AppConfig.defaultApiBaseUrl;
    return AppConfig.normalizeBaseUrl(raw);
  }

  Future<void> setApiBaseUrl(String url) async {
    await _prefs.setString(_apiBaseUrlKey, AppConfig.normalizeBaseUrl(url));
  }

  String? get rememberedEmail => _prefs.getString(_rememberedEmailKey);

  Future<void> setRememberedEmail(String? email) async {
    if (email == null || email.trim().isEmpty) {
      await _prefs.remove(_rememberedEmailKey);
    } else {
      await _prefs.setString(_rememberedEmailKey, email.trim());
    }
  }
}
