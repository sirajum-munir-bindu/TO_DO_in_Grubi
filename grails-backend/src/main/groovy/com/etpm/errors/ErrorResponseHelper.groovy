package com.etpm.errors

import groovy.transform.CompileStatic
import groovy.util.logging.Slf4j
import jakarta.servlet.http.HttpServletRequest
import org.postgresql.util.PSQLException

@CompileStatic
@Slf4j
class ErrorResponseHelper {

    static String requestId(HttpServletRequest request) {
        String existing = request?.getHeader('X-Request-Id')
        return (existing != null && !existing.trim().isEmpty()) ? existing.trim() : UUID.randomUUID().toString()
    }

    static Map<String, Object> errorBody(String code, String message, String reqId, Map<String, Object> details = [:]) {
        return [
            error: [
                code     : code,
                message  : message,
                details  : details ?: [:],
                requestId: reqId
            ]
        ] as Map<String, Object>
    }

    static ResolvedError resolveException(HttpServletRequest request, Throwable exception) {
        String reqId = requestId(request)
        Throwable cause = unwrap(exception)

        if (cause instanceof AppException) {
            AppException app = (AppException) cause
            return new ResolvedError(app.httpStatus, errorBody(app.errorCode, app.message, reqId, app.details))
        }

        PSQLException psql = findCause(cause, PSQLException)
        if (psql != null) {
            String state = psql.SQLState ?: ''
            switch (state) {
                case '23505':
                    String constraint = psql.serverErrorMessage?.constraint ?: ''
                    if (constraint == 'uq_tasks_one_doing_per_project') {
                        return new ResolvedError(409, errorBody(
                            'ONE_DOING_TASK_PER_PROJECT',
                            'Another task in this project is already in DOING status. Complete or pause it before starting another task.',
                            reqId
                        ))
                    }
                    return new ResolvedError(409, errorBody(
                        'UNIQUE_VIOLATION',
                        'A record with the same unique value already exists.',
                        reqId
                    ))
                case '23503':
                    return new ResolvedError(409, errorBody(
                        'FOREIGN_KEY_VIOLATION',
                        'Operation violates a database reference constraint.',
                        reqId
                    ))
                case '22P02':
                    return new ResolvedError(400, errorBody(
                        'INVALID_IDENTIFIER',
                        'One or more provided identifiers or values have an invalid format.',
                        reqId
                    ))
                default:
                    log.error("[reqId={}] Unhandled PostgreSQL error (SQLSTATE={})", reqId, state, psql)
                    return new ResolvedError(500, errorBody('DATABASE_ERROR', 'A database error occurred.', reqId))
            }
        }

        String method = request?.method ?: 'UNKNOWN'
        String uri = request?.requestURI ?: ''
        log.error("[reqId={}] Unhandled server error on {} {}", reqId, method, uri, cause)
        return new ResolvedError(500, errorBody('INTERNAL_ERROR', 'An unexpected internal error occurred.', reqId))
    }

    static ResolvedError resolveClientError(HttpServletRequest request, int statusCode, String message = null) {
        String reqId = requestId(request)
        String code
        String safeMsg
        switch (statusCode) {
            case 404:
                code = 'NOT_FOUND'
                safeMsg = "Endpoint not found: ${request?.method ?: ''} ${request?.requestURI ?: ''}".trim()
                break
            case 400:
                code = 'BAD_REQUEST'
                safeMsg = (message != null && !message.isEmpty()) ? message : 'Invalid request'
                break
            case 401:
                code = 'UNAUTHORIZED'
                safeMsg = (message != null && !message.isEmpty()) ? message : 'Authentication required'
                break
            case 403:
                code = 'FORBIDDEN'
                safeMsg = (message != null && !message.isEmpty()) ? message : 'Access denied'
                break
            case 413:
                code = 'PAYLOAD_TOO_LARGE'
                safeMsg = 'Request payload exceeds the allowed limit'
                break
            case 429:
                code = 'RATE_LIMIT_EXCEEDED'
                safeMsg = 'Too many requests'
                break
            default:
                code = 'CLIENT_ERROR'
                safeMsg = (message != null && !message.isEmpty()) ? message : 'Client error'
                break
        }
        return new ResolvedError(statusCode, errorBody(code, safeMsg, reqId))
    }

    private static Throwable unwrap(Throwable t) {
        Throwable curr = t
        while (curr != null && (curr.class.name.contains('InvokerInvocationException') ||
            curr.class.name.contains('UndeclaredThrowableException')) && curr.cause != null) {
            curr = curr.cause
        }
        return curr
    }

    private static <T extends Throwable> T findCause(Throwable t, Class<T> targetType) {
        Throwable curr = t
        int depth = 0
        while (curr != null && depth < 15) {
            if (targetType.isInstance(curr)) {
                return targetType.cast(curr)
            }
            curr = curr.cause
            depth++
        }
        return null
    }

    @CompileStatic
    static class ResolvedError {
        final int status
        final Map<String, Object> body

        ResolvedError(int status, Map<String, Object> body) {
            this.status = status
            this.body = body
        }
    }
}
