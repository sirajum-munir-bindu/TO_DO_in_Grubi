package com.etpm.security

import groovy.transform.CompileStatic
import jakarta.servlet.FilterChain
import jakarta.servlet.ServletException
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletRequestWrapper
import jakarta.servlet.http.HttpServletResponse
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

@CompileStatic
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class RequestIdFilter extends OncePerRequestFilter {
    static final String HEADER_NAME = 'X-Request-Id'

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        String existing = request.getHeader(HEADER_NAME)
        String reqId = (existing != null && !existing.trim().isEmpty()) ? existing.trim() : UUID.randomUUID().toString()
        response.setHeader(HEADER_NAME, reqId)
        HttpServletRequestWrapper wrapped = new HttpServletRequestWrapper(request) {
            @Override
            String getHeader(String name) {
                if (HEADER_NAME.equalsIgnoreCase(name)) {
                    return reqId
                }
                return super.getHeader(name)
            }
        }
        filterChain.doFilter(wrapped, response)
    }
}
