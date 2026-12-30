package com.etpm.cache

import groovy.transform.CompileStatic

@CompileStatic
class CacheKeys {
    static String userPermissions(UUID userId) { "perm:user:${userId}" }
    static String revokedJti(String jti) { "token:revoked:${jti}" }
    static String projectSummary(UUID projectId) { "proj:summary:${projectId}" }
    static String projectMembers(UUID projectId) { "proj:members:${projectId}" }
    static String getDashboardSuperAdmin() { 'dash:super_admin' }
    static String getDashboardAdmin() { 'dash:admin' }
    static String dashboardManager(UUID userId) { "dash:manager:${userId}" }
    static String dashboardEmployee(UUID userId) { "dash:employee:${userId}" }
    static String authRateLimit(String ip, long minute) { "ratelimit:auth:${ip}:${minute}" }
}
