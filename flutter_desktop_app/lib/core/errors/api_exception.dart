import 'package:dio/dio.dart';

class ApiException implements Exception {
  final int? statusCode;
  final String code;
  final String message;
  final Map<String, dynamic> details;
  final String? requestId;

  const ApiException({
    this.statusCode,
    required this.code,
    required this.message,
    this.details = const {},
    this.requestId,
  });

  bool get isUnauthorized => statusCode == 401;
  bool get isForbidden => statusCode == 403;
  bool get isConflict => statusCode == 409;
  bool get isRateLimited => statusCode == 429;
  bool get isNetworkError => statusCode == null;

  factory ApiException.fromDioException(DioException error) {
    final status = error.response?.statusCode;
    final data = error.response?.data;

    if (data is Map<String, dynamic>) {
      final errObj = data['error'];
      if (errObj is Map<String, dynamic>) {
        return ApiException(
          statusCode: status,
          code: errObj['code']?.toString() ?? _defaultCodeForStatus(status),
          message: errObj['message']?.toString() ?? _defaultMessageForStatus(status),
          details: errObj['details'] is Map<String, dynamic>
              ? Map<String, dynamic>.from(errObj['details'] as Map)
              : const {},
          requestId: errObj['requestId']?.toString(),
        );
      }
    }

    switch (error.type) {
      case DioExceptionType.connectionTimeout:
      case DioExceptionType.sendTimeout:
      case DioExceptionType.receiveTimeout:
      case DioExceptionType.transformTimeout:
        return const ApiException(
          code: 'TIMEOUT',
          message: 'The server took too long to respond. Please try again.',
        );
      case DioExceptionType.connectionError:
        return const ApiException(
          code: 'NETWORK_ERROR',
          message: 'Cannot reach the server. Check the server URL and your connection.',
        );
      case DioExceptionType.cancel:
        return const ApiException(
          code: 'CANCELLED',
          message: 'Request was cancelled.',
        );
      case DioExceptionType.badResponse:
        return ApiException(
          statusCode: status,
          code: _defaultCodeForStatus(status),
          message: _defaultMessageForStatus(status),
        );
      case DioExceptionType.badCertificate:
        return const ApiException(
          code: 'TLS_ERROR',
          message: 'Secure connection failed due to an invalid TLS certificate.',
        );
      case DioExceptionType.unknown:
        return const ApiException(
          code: 'NETWORK_ERROR',
          message: 'An unexpected network error occurred. Please try again.',
        );
    }
  }

  static String _defaultCodeForStatus(int? status) {
    return switch (status) {
      400 => 'BAD_REQUEST',
      401 => 'UNAUTHORIZED',
      403 => 'FORBIDDEN',
      404 => 'NOT_FOUND',
      409 => 'CONFLICT',
      422 => 'VALIDATION_ERROR',
      429 => 'RATE_LIMIT_EXCEEDED',
      500 => 'INTERNAL_ERROR',
      503 => 'SERVICE_UNAVAILABLE',
      _ => 'API_ERROR',
    };
  }

  static String _defaultMessageForStatus(int? status) {
    return switch (status) {
      400 => 'The request contains invalid data. Please review your input.',
      401 => 'Your session has expired. Please sign in again.',
      403 => 'You do not have permission to perform this action.',
      404 => 'The requested resource was not found.',
      409 => 'This action conflicts with the current state.',
      422 => 'Validation failed. Please check the highlighted fields.',
      429 => 'Too many requests. Please wait a minute and try again.',
      500 => 'A server error occurred. Please try again later.',
      503 => 'The service is temporarily unavailable.',
      _ => 'An unexpected error occurred.',
    };
  }

  @override
  String toString() => message;
}

String extractErrorMessage(Object error, [String fallback = 'An unexpected error occurred.']) {
  if (error is ApiException) return error.message;
  if (error is DioException) return ApiException.fromDioException(error).message;
  return fallback;
}
