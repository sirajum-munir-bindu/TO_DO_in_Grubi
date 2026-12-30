package com.etpm.cache

import com.etpm.config.AppConfig
import com.fasterxml.jackson.databind.ObjectMapper
import groovy.transform.CompileStatic
import groovy.util.logging.Slf4j
import io.lettuce.core.ClientOptions
import io.lettuce.core.RedisClient
import io.lettuce.core.RedisURI
import io.lettuce.core.SetArgs
import io.lettuce.core.TimeoutOptions
import io.lettuce.core.api.StatefulRedisConnection
import jakarta.annotation.PostConstruct
import jakarta.annotation.PreDestroy
import org.springframework.stereotype.Service

import java.time.Duration
import java.util.concurrent.TimeUnit

@CompileStatic
@Slf4j
@Service
class ValkeyCacheService {
    private final AppConfig appConfig
    private final ObjectMapper objectMapper

    private volatile RedisClient client
    private volatile StatefulRedisConnection<String, String> conn

    ValkeyCacheService(AppConfig appConfig, ObjectMapper objectMapper) {
        this.appConfig = appConfig
        this.objectMapper = objectMapper
    }

    @PostConstruct
    void init() {
        if (!appConfig.valkey.enabled) {
            return
        }
        try {
            long timeoutMs = appConfig.valkey.commandTimeoutMs
            RedisURI uri = RedisURI.create(appConfig.valkey.uri)
            uri.timeout = Duration.ofMillis(timeoutMs)
            RedisClient c = RedisClient.create(uri)
            c.options = ClientOptions.builder()
                .timeoutOptions(TimeoutOptions.enabled(Duration.ofMillis(timeoutMs)))
                .autoReconnect(true)
                .build()
            this.client = c
            StatefulRedisConnection<String, String> connection = c.connect()
            connection.sync().ping()
            this.conn = connection
            log.info('Connected to Valkey cache successfully')
        } catch (Exception ex) {
            log.warn("Valkey unavailable at startup ({}). Continuing with graceful PostgreSQL fallback.", ex.message)
        }
    }

    @PreDestroy
    void shutdown() {
        try {
            conn?.close()
        } catch (Exception ignored) {
        }
        try {
            client?.shutdown(0, 500, TimeUnit.MILLISECONDS)
        } catch (Exception ignored) {
        }
        conn = null
        client = null
    }

    private StatefulRedisConnection<String, String> getConnection() {
        if (!appConfig.valkey.enabled) {
            return null
        }
        StatefulRedisConnection<String, String> current = conn
        if (current != null && current.isOpen()) {
            return current
        }
        RedisClient c = client
        if (c == null) {
            return null
        }
        try {
            StatefulRedisConnection<String, String> reconnected = c.connect()
            conn = reconnected
            return reconnected
        } catch (Exception ignored) {
            return null
        }
    }

    boolean isHealthy() {
        StatefulRedisConnection<String, String> c = connection
        if (c == null) {
            return false
        }
        try {
            return 'PONG' == c.sync().ping()
        } catch (Exception ignored) {
            return false
        }
    }

    String getRaw(String key) {
        StatefulRedisConnection<String, String> c = connection
        if (c == null) {
            return null
        }
        try {
            return c.sync().get(key)
        } catch (Exception ex) {
            log.warn("Valkey GET failed for key={}: {}", key, ex.message)
            return null
        }
    }

    void setRaw(String key, String value, long ttlSeconds) {
        if (ttlSeconds <= 0) {
            return
        }
        StatefulRedisConnection<String, String> c = connection
        if (c == null) {
            return
        }
        try {
            c.sync().set(key, value, SetArgs.Builder.ex(ttlSeconds))
        } catch (Exception ex) {
            log.warn("Valkey SET failed for key={}: {}", key, ex.message)
        }
    }

    <T> T getJson(String key, Class<T> type) {
        String raw = getRaw(key)
        if (raw == null) {
            return null
        }
        try {
            return objectMapper.readValue(raw, type)
        } catch (Exception ignored) {
            return null
        }
    }

    void setJson(String key, Object value, long ttlSeconds) {
        try {
            setRaw(key, objectMapper.writeValueAsString(value), ttlSeconds)
        } catch (Exception ex) {
            log.warn("Valkey JSON serialization failed for key={}: {}", key, ex.message)
        }
    }

    void delete(String... keys) {
        if (keys == null || keys.length == 0) {
            return
        }
        StatefulRedisConnection<String, String> c = connection
        if (c == null) {
            return
        }
        try {
            c.sync().del(keys)
        } catch (Exception ex) {
            log.warn("Valkey DEL failed for keys={}: {}", keys.join(','), ex.message)
        }
    }

    Long incrementWithExpiry(String key, long ttlSeconds) {
        StatefulRedisConnection<String, String> c = connection
        if (c == null) {
            return null
        }
        try {
            long count = c.sync().incr(key)
            if (count == 1L) {
                c.sync().expire(key, ttlSeconds)
            }
            return count
        } catch (Exception ex) {
            log.warn("Valkey INCR failed for key={}: {}", key, ex.message)
            return null
        }
    }

    void invalidateProject(UUID projectId, UUID managerId, Collection<UUID> affectedUserIds = []) {
        List<String> keys = [
            CacheKeys.projectSummary(projectId),
            CacheKeys.projectMembers(projectId),
            CacheKeys.dashboardSuperAdmin,
            CacheKeys.dashboardAdmin
        ]
        if (managerId != null) {
            keys.add(CacheKeys.dashboardManager(managerId))
        }
        if (affectedUserIds != null) {
            affectedUserIds.unique().each { UUID uid ->
                if (uid != null) {
                    keys.add(CacheKeys.dashboardEmployee(uid))
                }
            }
        }
        delete(keys as String[])
    }

    void invalidateUserAuth(UUID userId) {
        delete(
            CacheKeys.userPermissions(userId),
            CacheKeys.dashboardSuperAdmin,
            CacheKeys.dashboardAdmin,
            CacheKeys.dashboardManager(userId),
            CacheKeys.dashboardEmployee(userId)
        )
    }

    void invalidateGlobalDashboards() {
        delete(CacheKeys.dashboardSuperAdmin, CacheKeys.dashboardAdmin)
    }
}
