import 'dart:async';

import 'package:dio/dio.dart';

import '../storage/token_storage.dart';
import 'api_endpoints.dart';

/// Attaches Bearer JWT on protected requests, manages the HttpOnly
/// `etpm_refresh_token` cookie securely on desktop (zero backend changes),
/// and performs single-flight refresh + retry on 401 responses.
class AuthCookieInterceptor extends Interceptor {
  final Dio dio;
  final TokenStorage tokenStorage;
  final Future<void> Function()? onSessionExpired;

  Completer<String?>? _refreshCompleter;

  AuthCookieInterceptor({
    required this.dio,
    required this.tokenStorage,
    this.onSessionExpired,
  });

  static String? extractRefreshCookie(Headers headers) {
    final setCookies = headers['set-cookie'] ?? const [];
    for (final raw in setCookies) {
      final parts = raw.split(';');
      if (parts.isEmpty) continue;
      final kv = parts.first.trim();
      if (kv.startsWith('etpm_refresh_token=')) {
        final value = kv.substring('etpm_refresh_token='.length);
        return value.isEmpty ? '' : value;
      }
    }
    return null;
  }

  static bool _isAuthRoute(String path) =>
      path.contains(ApiEndpoints.login) ||
      path.contains(ApiEndpoints.refresh) ||
      path.contains(ApiEndpoints.logout);

  @override
  void onRequest(RequestOptions options, RequestInterceptorHandler handler) {
    final path = options.path;
    final accessToken = tokenStorage.accessToken;
    if (accessToken != null && accessToken.isNotEmpty && !_isAuthRoute(path)) {
      options.headers['Authorization'] = 'Bearer $accessToken';
    }

    if (path.contains(ApiEndpoints.refresh) || path.contains(ApiEndpoints.logout)) {
      final refresh = tokenStorage.refreshCookie;
      if (refresh != null && refresh.isNotEmpty) {
        options.headers['Cookie'] = 'etpm_refresh_token=$refresh';
      }
    }
    handler.next(options);
  }

  @override
  void onResponse(Response<dynamic> response, ResponseInterceptorHandler handler) {
    final newCookie = extractRefreshCookie(response.headers);
    if (newCookie != null) {
      // Fire-and-forget update (in-memory updated synchronously in TokenStorage)
      if (newCookie.isEmpty) {
        unawaited(tokenStorage.saveRefreshCookie(null));
      } else {
        unawaited(tokenStorage.saveRefreshCookie(newCookie));
      }
    }
    handler.next(response);
  }

  @override
  Future<void> onError(DioException err, ErrorInterceptorHandler handler) async {
    final status = err.response?.statusCode;
    final reqOptions = err.requestOptions;
    final alreadyRetried = reqOptions.extra['__etpm_retried'] == true;

    if (status == 401 &&
        !alreadyRetried &&
        !_isAuthRoute(reqOptions.path) &&
        tokenStorage.refreshCookie != null &&
        tokenStorage.refreshCookie!.isNotEmpty) {
      final newToken = await _refreshSingleFlight();
      if (newToken != null && newToken.isNotEmpty) {
        reqOptions.extra['__etpm_retried'] = true;
        reqOptions.headers['Authorization'] = 'Bearer $newToken';
        try {
          final retried = await dio.fetch<dynamic>(reqOptions);
          handler.resolve(retried);
          return;
        } on DioException catch (retryErr) {
          handler.next(retryErr);
          return;
        }
      }
      if (onSessionExpired != null) {
        await onSessionExpired!();
      }
    }
    handler.next(err);
  }

  Future<String?> _refreshSingleFlight() async {
    if (_refreshCompleter != null) {
      return _refreshCompleter!.future;
    }
    final completer = Completer<String?>();
    _refreshCompleter = completer;
    try {
      final refreshCookie = tokenStorage.refreshCookie;
      final res = await Dio(
        BaseOptions(
          baseUrl: dio.options.baseUrl,
          connectTimeout: dio.options.connectTimeout,
          receiveTimeout: dio.options.receiveTimeout,
          headers: {
            'Accept': 'application/json',
            'Content-Type': 'application/json',
            if (refreshCookie != null && refreshCookie.isNotEmpty)
              'Cookie': 'etpm_refresh_token=$refreshCookie',
          },
        ),
      ).post<Map<String, dynamic>>(ApiEndpoints.refresh, data: const <String, dynamic>{});

      final newCookie = extractRefreshCookie(res.headers);
      if (newCookie != null && newCookie.isNotEmpty) {
        await tokenStorage.saveRefreshCookie(newCookie);
      }
      final data = res.data?['data'];
      final accessToken = data is Map ? data['accessToken']?.toString() : null;
      if (accessToken != null && accessToken.isNotEmpty) {
        await tokenStorage.saveAccessToken(accessToken);
        completer.complete(accessToken);
        return accessToken;
      }
      await tokenStorage.clearAll();
      completer.complete(null);
      return null;
    } catch (_) {
      await tokenStorage.clearAll();
      completer.complete(null);
      return null;
    } finally {
      _refreshCompleter = null;
    }
  }
}
