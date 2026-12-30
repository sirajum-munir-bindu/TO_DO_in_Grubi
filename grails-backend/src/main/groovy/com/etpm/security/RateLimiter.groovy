package com.etpm.security

import com.etpm.cache.CacheKeys
import com.etpm.cache.ValkeyCacheService
import com.etpm.config.AppConfig
import com.etpm.errors.TooManyRequestsException
import groovy.transform.CompileStatic
import org.springframework.stereotype.Component

import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

@CompileStatic
@Component
class RateLimiter {
    private final AppConfig appConfig
    private final ValkeyCacheService valkey
    private final ConcurrentHashMap<String, AtomicLong> localBuckets = new ConcurrentHashMap<>()

    RateLimiter(AppConfig appConfig, ValkeyCacheService valkey) {
        this.appConfig = appConfig
        this.valkey = valkey
    }

    void checkAuthAttempt(String clientIp) {
        int limit = appConfig.auth.rateLimitPerMinute
        long minute = Math.floorDiv(Instant.now().epochSecond, 60L)
        String key = CacheKeys.authRateLimit(clientIp ?: 'unknown', minute)

        Long valkeyCount = valkey.incrementWithExpiry(key, 65L)
        long count
        if (valkeyCount != null) {
            count = valkeyCount.longValue()
        } else {
            if (localBuckets.size() > 5000) {
                localBuckets.clear()
            }
            AtomicLong bucket = localBuckets.computeIfAbsent(key) { new AtomicLong(0L) }
            count = bucket.incrementAndGet()
        }

        if (count > limit) {
            throw new TooManyRequestsException('Too many authentication attempts. Please wait a minute and try again.')
        }
    }
}
