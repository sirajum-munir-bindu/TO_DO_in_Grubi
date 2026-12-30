package com.etpm.errors

import groovy.transform.CompileStatic

@CompileStatic
abstract class AppException extends RuntimeException {
    final int httpStatus
    final String errorCode
    final Map<String, Object> details

    AppException(int httpStatus, String errorCode, String message, Map<String, Object> details = [:]) {
        super(message)
        this.httpStatus = httpStatus
        this.errorCode = errorCode
        this.details = details ?: [:]
    }
}

@CompileStatic
class BadRequestException extends AppException {
    BadRequestException(String message, String code = 'BAD_REQUEST', Map<String, Object> details = [:]) {
        super(400, code, message, details)
    }
}

@CompileStatic
class UnauthorizedException extends AppException {
    UnauthorizedException(String message = 'Authentication required', String code = 'UNAUTHORIZED') {
        super(401, code, message)
    }
}

@CompileStatic
class ForbiddenException extends AppException {
    ForbiddenException(String message = 'You do not have permission to perform this action', String code = 'FORBIDDEN') {
        super(403, code, message)
    }
}

@CompileStatic
class NotFoundException extends AppException {
    NotFoundException(String message, String code = 'NOT_FOUND') {
        super(404, code, message)
    }
}

@CompileStatic
class ConflictException extends AppException {
    ConflictException(String message, String code = 'CONFLICT', Map<String, Object> details = [:]) {
        super(409, code, message, details)
    }
}

@CompileStatic
class TooManyRequestsException extends AppException {
    TooManyRequestsException(String message = 'Too many requests. Please try again later.') {
        super(429, 'RATE_LIMIT_EXCEEDED', message)
    }
}
