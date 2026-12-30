package com.etpm.security

import groovy.transform.CompileStatic
import jakarta.servlet.FilterChain
import jakarta.servlet.ServletException
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

@CompileStatic
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
class SecurityHeadersFilter extends OncePerRequestFilter {
    private static final String DEFAULT_CSP = "default-src 'self'; frame-ancestors 'none'; base-uri 'self'"
    private static final String DOCS_CSP = "default-src 'self' https://unpkg.com 'unsafe-inline'; img-src 'self' data: https://unpkg.com"

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        response.setHeader('X-Frame-Options', 'DENY')
        response.setHeader('X-Content-Type-Options', 'nosniff')
        response.setHeader('Referrer-Policy', 'strict-origin-when-cross-origin')
        response.setHeader('Content-Security-Policy', '/api/docs' == request.requestURI ? DOCS_CSP : DEFAULT_CSP)
        filterChain.doFilter(request, response)
    }
}
