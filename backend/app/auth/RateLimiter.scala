package auth

import cache.ValkeyCacheService
import config.AppConfig
import errors.TooManyRequestsException

import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import javax.inject.{Inject, Singleton}

@Singleton
class RateLimiter @Inject()(
  appConfig: AppConfig,
  valkey: ValkeyCacheService
):
  private val localBuckets = new ConcurrentHashMap[String, AtomicLong]()

  def checkAuthAttempt(clientIp: String): Unit =
    val limit  = appConfig.auth.rateLimitPerMinute
    val minute = Instant.now().getEpochSecond / 60L
    val key    = cache.CacheKeys.authRateLimit(clientIp, minute)

    val count = valkey.incrementWithExpiry(key, 65L).getOrElse {
      // Fallback in-memory counter when Valkey is unavailable
      if localBuckets.size() > 5000 then localBuckets.clear()
      val bucket = localBuckets.computeIfAbsent(key, _ => new AtomicLong(0L))
      bucket.incrementAndGet()
    }

    if count > limit then
      throw new TooManyRequestsException("Too many authentication attempts. Please wait a minute and try again.")
