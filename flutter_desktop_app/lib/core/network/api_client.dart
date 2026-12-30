import 'package:dio/dio.dart';

import '../config/app_config.dart';
import '../errors/api_exception.dart';
import '../storage/token_storage.dart';
import 'api_interceptors.dart';

class ApiClient {
  late final Dio dio;
  final TokenStorage tokenStorage;

  ApiClient({
    required String baseUrl,
    required this.tokenStorage,
    Future<void> Function()? onSessionExpired,
  }) {
    dio = Dio(
      BaseOptions(
        baseUrl: AppConfig.normalizeBaseUrl(baseUrl),
        connectTimeout: AppConfig.connectTimeout,
        receiveTimeout: AppConfig.receiveTimeout,
        sendTimeout: AppConfig.sendTimeout,
        headers: const {
          'Accept': 'application/json',
          'Content-Type': 'application/json',
        },
      ),
    );
    dio.interceptors.add(
      AuthCookieInterceptor(
        dio: dio,
        tokenStorage: tokenStorage,
        onSessionExpired: onSessionExpired,
      ),
    );
  }

  void updateBaseUrl(String newBaseUrl) {
    dio.options.baseUrl = AppConfig.normalizeBaseUrl(newBaseUrl);
  }

  Future<dynamic> get(String path, {Map<String, dynamic>? queryParameters}) async {
    try {
      final res = await dio.get<dynamic>(
        path,
        queryParameters: _cleanParams(queryParameters),
      );
      return res.data;
    } on DioException catch (e) {
      throw ApiException.fromDioException(e);
    }
  }

  Future<dynamic> post(String path, {Object? data}) async {
    try {
      final res = await dio.post<dynamic>(path, data: data ?? const <String, dynamic>{});
      return res.data;
    } on DioException catch (e) {
      throw ApiException.fromDioException(e);
    }
  }

  Future<dynamic> put(String path, {Object? data}) async {
    try {
      final res = await dio.put<dynamic>(path, data: data ?? const <String, dynamic>{});
      return res.data;
    } on DioException catch (e) {
      throw ApiException.fromDioException(e);
    }
  }

  Future<dynamic> patch(String path, {Object? data}) async {
    try {
      final res = await dio.patch<dynamic>(path, data: data ?? const <String, dynamic>{});
      return res.data;
    } on DioException catch (e) {
      throw ApiException.fromDioException(e);
    }
  }

  Future<dynamic> delete(String path) async {
    try {
      final res = await dio.delete<dynamic>(path);
      return res.data;
    } on DioException catch (e) {
      throw ApiException.fromDioException(e);
    }
  }

  Map<String, dynamic>? _cleanParams(Map<String, dynamic>? raw) {
    if (raw == null) return null;
    final cleaned = <String, dynamic>{};
    raw.forEach((k, v) {
      if (v != null && v.toString().trim().isNotEmpty) {
        cleaned[k] = v is String ? v.trim() : v;
      }
    });
    return cleaned.isEmpty ? null : cleaned;
  }
}
