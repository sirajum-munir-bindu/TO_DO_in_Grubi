package com.etpm

import com.etpm.controller.BaseApiController
import com.etpm.errors.ErrorResponseHelper

class ErrorController extends BaseApiController {

    def notFound() {
        ErrorResponseHelper.ResolvedError resolved = ErrorResponseHelper.resolveClientError(request, 404)
        writeJson(response, resolved.status, resolved.body)
    }

    def methodNotAllowed() {
        ErrorResponseHelper.ResolvedError resolved = ErrorResponseHelper.resolveClientError(
            request, 405, "Method ${request.method} is not allowed on ${request.requestURI}"
        )
        writeJson(response, resolved.status, resolved.body)
    }

    def internalError() {
        Throwable ex = request.exception ?: (Throwable) request.getAttribute('jakarta.servlet.error.exception')
        String msg = ex?.message ?: ''
        String causeMsg = ex?.cause?.message ?: ''
        if (msg.contains('Invalid action name:') || causeMsg.contains('Invalid action name:') ||
            msg.contains('No controller action matching') || ex?.class?.name?.contains('HttpRequestMethodNotSupported')) {
            String uri = (String) request.getAttribute('jakarta.servlet.error.request_uri') ?: request.requestURI
            ErrorResponseHelper.ResolvedError resolved = ErrorResponseHelper.resolveClientError(
                request, 405, "Method ${request.method} is not allowed on ${uri}"
            )
            writeJson(response, resolved.status, resolved.body)
            return
        }
        ErrorResponseHelper.ResolvedError resolved = ex != null
            ? ErrorResponseHelper.resolveException(request, ex)
            : ErrorResponseHelper.resolveClientError(request, 500, 'An unexpected internal error occurred.')
        writeJson(response, resolved.status, resolved.body)
    }
}
