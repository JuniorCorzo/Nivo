package dev.angelcorzo.nivo.infrastructure.security.ratelimit;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

/**
 * Distributed token bucket rate limiter backed by an atomic Redis Lua script with a lock-free circuit breaker
 * (fail-closed) and a bounded per-key local store for Redis-disabled environments.
 */
@Slf4j
@Component
public class TokenBucketRateLimiter {

  private static final int DEFAULT_MAX_BUCKETS = 10_000;
  private static final int DEFAULT_CB_FAILURE_THRESHOLD = 3;
  private static final long DEFAULT_CB_OPEN_DURATION_MS = 30_000L;
  private static final String KEY_PREFIX = "ratelimit:public:";

  @SuppressWarnings("rawtypes")
  private static final DefaultRedisScript<List> TOKEN_BUCKET_SCRIPT = createTokenBucketScript();

  private final long capacity;
  private final long refillTokensPerMinute;
  private final double refillRatePerMs;
  private final long ttlMs;
  private final int maxBuckets;
  private final StringRedisTemplate redisTemplate;
  private final LongSupplier clockMs;
  private final Map<String, Bucket> localBuckets;

  private final int failureThreshold;
  private final long openDurationMs;
  private final AtomicInteger consecutiveFailures = new AtomicInteger(0);
  private final AtomicLong circuitOpenUntilMs = new AtomicLong(0L);
  private final AtomicBoolean halfOpenProbeInFlight = new AtomicBoolean(false);

  /** Creates a rate limiter with default 60 req/min, using Redis when enabled and available. */
  @Autowired
  public TokenBucketRateLimiter(
    final ObjectProvider<StringRedisTemplate> redisTemplateProvider,
    @Value("${nivo.ratelimit.redis-enabled:true}") final boolean redisEnabled,
    @Value("${nivo.ratelimit.circuit-breaker.failure-threshold:3}") final int failureThreshold,
    @Value("${nivo.ratelimit.circuit-breaker.open-duration-ms:30000}") final long openDurationMs) {
    this(
      60,
      60,
      DEFAULT_MAX_BUCKETS,
      redisEnabled ? redisTemplateProvider.getIfAvailable() : null,
      System::currentTimeMillis,
      failureThreshold,
      openDurationMs);
  }

  /** Creates an in-memory per-key rate limiter with default 60 requests/minute. */
  public TokenBucketRateLimiter() {
    this(60, 60, DEFAULT_MAX_BUCKETS, null, System::currentTimeMillis, DEFAULT_CB_FAILURE_THRESHOLD,
      DEFAULT_CB_OPEN_DURATION_MS);
  }

  /** Creates an in-memory per-key rate limiter with custom capacity and refill rate. */
  public TokenBucketRateLimiter(final long capacity, final long refillTokensPerMinute) {
    this(capacity, refillTokensPerMinute, DEFAULT_MAX_BUCKETS, null, System::currentTimeMillis,
      DEFAULT_CB_FAILURE_THRESHOLD, DEFAULT_CB_OPEN_DURATION_MS);
  }

  /** Creates an in-memory per-key rate limiter with custom capacity, refill rate, and max keys. */
  public TokenBucketRateLimiter(final long capacity, final long refillTokensPerMinute, final int maxBuckets) {
    this(capacity, refillTokensPerMinute, maxBuckets, null, System::currentTimeMillis,
      DEFAULT_CB_FAILURE_THRESHOLD, DEFAULT_CB_OPEN_DURATION_MS);
  }

  TokenBucketRateLimiter(
    final long capacity,
    final long refillTokensPerMinute,
    final int maxBuckets,
    final StringRedisTemplate redisTemplate,
    final LongSupplier clockMs,
    final int failureThreshold,
    final long openDurationMs) {
    this.capacity = capacity;
    this.refillTokensPerMinute = refillTokensPerMinute;
    this.refillRatePerMs = (double) refillTokensPerMinute / 60000.0;
    this.ttlMs = Math.max(TimeUnit.MINUTES.toMillis(2),
      (long) Math.ceil(capacity / Math.max(1e-9, this.refillRatePerMs)) + TimeUnit.MINUTES.toMillis(1));
    this.maxBuckets = Math.max(1, maxBuckets);
    this.redisTemplate = redisTemplate;
    this.clockMs = clockMs;
    this.localBuckets = redisTemplate == null ? new ConcurrentHashMap<>() : null;
    this.failureThreshold = Math.max(1, failureThreshold);
    this.openDurationMs = Math.max(1_000L, openDurationMs);
  }

  /** Evaluates and consumes 1 token for {@code key} in a single atomic operation. */
  public RateLimitDecision consume(final String key) {
    if (this.redisTemplate == null) {
      return consumeLocal(key);
    }
    return consumeWithRedisCircuitBreaker(key);
  }

  public boolean tryConsume(final String key) {
    return consume(key).allowed();
  }

  public long getRemainingTokens(final String key) {
    if (this.redisTemplate == null) {
      synchronized (this.localBuckets) {
        final Bucket bucket = this.localBuckets.get(key);
        return bucket == null ? this.capacity : bucket.getAvailableTokens(this.clockMs.getAsLong());
      }
    }
    if (isCircuitOpen(this.clockMs.getAsLong())) {
      return 0L;
    }
    final List<Long> redisResult = executeRedisScript(key, 0);
    return redisResult != null ? redisResult.get(1) : 0L;
  }

  public long getSecondsUntilRefill(final String key) {
    final long now = this.clockMs.getAsLong();
    if (this.redisTemplate == null) {
      synchronized (this.localBuckets) {
        final Bucket bucket = this.localBuckets.get(key);
        return bucket == null ? 0L : bucket.getSecondsUntilRefill(now);
      }
    }
    final long openUntil = this.circuitOpenUntilMs.get();
    if (openUntil > now) {
      return Math.max(1L, (openUntil - now + 999L) / 1000L);
    }
    final List<Long> redisResult = executeRedisScript(key, 0);
    return redisResult != null ? redisResult.get(2) : Math.max(1L, this.openDurationMs / 1000L);
  }

  private RateLimitDecision consumeLocal(final String key) {
    synchronized (this.localBuckets) {
      final long now = this.clockMs.getAsLong();
      final Bucket bucket = getOrCreateLocalBucket(key, now);
      if (bucket == null) {
        return RateLimitDecision.unavailable(1L);
      }
      if (bucket.tryConsume(now)) {
        return RateLimitDecision.allowed(bucket.getAvailableTokens(now));
      }
      return RateLimitDecision.rejected(bucket.getSecondsUntilRefill(now));
    }
  }

  private Bucket getOrCreateLocalBucket(final String key, final long now) {
    final Bucket existing = this.localBuckets.get(key);
    if (existing != null) {
      return existing;
    }
    if (this.localBuckets.size() >= this.maxBuckets) {
      this.localBuckets.entrySet().removeIf(entry -> entry.getValue().isFull(now));
    }
    if (this.localBuckets.size() >= this.maxBuckets) {
      return null;
    }
    final Bucket created = new Bucket(this.capacity, this.refillTokensPerMinute, now);
    this.localBuckets.put(key, created);
    return created;
  }

  private RateLimitDecision consumeWithRedisCircuitBreaker(final String key) {
    final long now = this.clockMs.getAsLong();
    final long openUntil = this.circuitOpenUntilMs.get();
    if (openUntil > now) {
      final long retryAfter = Math.max(1L, (openUntil - now + 999L) / 1000L);
      return RateLimitDecision.unavailable(retryAfter);
    }

    final boolean isHalfOpen = openUntil > 0L;
    if (isHalfOpen && !this.halfOpenProbeInFlight.compareAndSet(false, true)) {
      return RateLimitDecision.unavailable(1L);
    }

    try {
      final List<Long> redisResult = executeRedisScript(key, 1);
      if (redisResult == null) {
        return handleRedisFailure(now, isHalfOpen);
      }
      this.consecutiveFailures.set(0);
      this.circuitOpenUntilMs.set(0L);
      if (redisResult.get(0) == 1L) {
        return RateLimitDecision.allowed(redisResult.get(1));
      }
      return RateLimitDecision.rejected(Math.max(1L, redisResult.get(2)));
    } finally {
      if (isHalfOpen) {
        this.halfOpenProbeInFlight.set(false);
      }
    }
  }

  private RateLimitDecision handleRedisFailure(final long now, final boolean isHalfOpen) {
    final int failures = this.consecutiveFailures.incrementAndGet();
    if (isHalfOpen || failures >= this.failureThreshold) {
      this.circuitOpenUntilMs.set(now + this.openDurationMs);
      log.warn("Redis rate-limit circuit opened for {}ms after {} failure(s)", this.openDurationMs, failures);
    }
    return RateLimitDecision.unavailable(Math.max(1L, this.openDurationMs / 1000L));
  }

  private boolean isCircuitOpen(final long now) {
    return this.circuitOpenUntilMs.get() > now;
  }

  @SuppressWarnings("unchecked")
  private List<Long> executeRedisScript(final String key, final int requested) {
    try {
      final List<?> result = this.redisTemplate.execute(
        TOKEN_BUCKET_SCRIPT,
        List.of(KEY_PREFIX + key),
        String.valueOf(this.capacity),
        String.valueOf(this.refillRatePerMs),
        String.valueOf(requested),
        String.valueOf(this.ttlMs));
      if (result == null || result.size() < 3) {
        return null;
      }
      return List.of(toLong(result.get(0)), toLong(result.get(1)), toLong(result.get(2)));
    } catch (DataAccessException ex) {
      log.debug("Redis rate-limit command failed for key {}: {}", key, ex.getMessage());
      return null;
    }
  }

  private static long toLong(final Object value) {
    if (value instanceof Number num) {
      return num.longValue();
    }
    return Long.parseLong(String.valueOf(value));
  }

  @SuppressWarnings("rawtypes")
  private static DefaultRedisScript<List> createTokenBucketScript() {
    final DefaultRedisScript<List> script = new DefaultRedisScript<>();
    script.setResultType(List.class);
    script.setLocation(new ClassPathResource("scripts/token-bucket.lua"));
    return script;
  }

  private static class Bucket {
    private final long capacity;
    private final double refillRatePerMs;
    private double tokens;
    private long lastRefillTime;

    Bucket(final long capacity, final long refillTokensPerMinute, final long now) {
      this.capacity = capacity;
      this.refillRatePerMs = (double) refillTokensPerMinute / 60000.0;
      this.tokens = capacity;
      this.lastRefillTime = now;
    }

    synchronized boolean tryConsume(final long now) {
      refill(now);
      if (tokens >= 1.0) {
        tokens -= 1.0;
        return true;
      }
      return false;
    }

    synchronized long getAvailableTokens(final long now) {
      refill(now);
      return (long) tokens;
    }

    synchronized long getSecondsUntilRefill(final long now) {
      refill(now);
      if (tokens >= 1.0) {
        return 0L;
      }
      final double missing = 1.0 - tokens;
      final long msNeeded = (long) Math.ceil(missing / refillRatePerMs);
      return Math.max(1L, (msNeeded + 999L) / 1000L);
    }

    synchronized boolean isFull(final long now) {
      refill(now);
      return tokens >= capacity;
    }

    private void refill(final long now) {
      final long delta = now - lastRefillTime;
      if (delta > 0) {
        tokens = Math.min(capacity, tokens + delta * refillRatePerMs);
        lastRefillTime = now;
      }
    }
  }
}
