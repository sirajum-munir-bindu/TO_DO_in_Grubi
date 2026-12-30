import 'package:dio/dio.dart';
import 'package:etpm_desktop/core/config/app_config.dart';
import 'package:etpm_desktop/core/errors/api_exception.dart';
import 'package:etpm_desktop/core/network/api_interceptors.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  group('AppConfig URL normalization', () {
    test('strips trailing slashes and /api suffix', () {
      expect(AppConfig.normalizeBaseUrl('http://localhost:8080/'), 'http://localhost:8080');
      expect(AppConfig.normalizeBaseUrl('http://localhost:8080/api/'), 'http://localhost:8080');
      expect(AppConfig.normalizeBaseUrl('https://api.example.com/api'), 'https://api.example.com');
    });
  });

  group('AuthCookieInterceptor', () {
    test('extracts etpm_refresh_token cookie value from Set-Cookie header', () {
      final headers = Headers.fromMap({
        'set-cookie': [
          'etpm_refresh_token=abc123XYZ; Path=/api/auth; Max-Age=604800; HttpOnly; SameSite=Strict',
        ],
      });
      expect(AuthCookieInterceptor.extractRefreshCookie(headers), 'abc123XYZ');
    });

    test('returns empty string when server clears cookie', () {
      final headers = Headers.fromMap({
        'set-cookie': ['etpm_refresh_token=; Path=/api/auth; Max-Age=0; HttpOnly'],
      });
      expect(AuthCookieInterceptor.extractRefreshCookie(headers), '');
    });
  });

  group('ApiException mapping', () {
    test('extracts backend error envelope cleanly', () {
      final req = RequestOptions(path: '/api/tasks/1/status');
      final res = Response<Map<String, dynamic>>(
        requestOptions: req,
        statusCode: 409,
        data: {
          'error': {
            'code': 'ONE_DOING_TASK_PER_PROJECT',
            'message': 'Another task is already in DOING status.',
            'details': {'blockingTaskId': 't9'},
            'requestId': 'req-123',
          },
        },
      );
      final err = ApiException.fromDioException(
        DioException(requestOptions: req, response: res, type: DioExceptionType.badResponse),
      );
      expect(err.statusCode, 409);
      expect(err.isConflict, isTrue);
      expect(err.code, 'ONE_DOING_TASK_PER_PROJECT');
      expect(err.requestId, 'req-123');
      expect(err.message, 'Another task is already in DOING status.');
    });

    test('maps timeout and connection errors without leaking internals', () {
      final req = RequestOptions(path: '/api/projects');
      final timeoutErr = ApiException.fromDioException(
        DioException(requestOptions: req, type: DioExceptionType.connectionTimeout),
      );
      expect(timeoutErr.code, 'TIMEOUT');
      expect(timeoutErr.isNetworkError, isTrue);
    });
  });
}
