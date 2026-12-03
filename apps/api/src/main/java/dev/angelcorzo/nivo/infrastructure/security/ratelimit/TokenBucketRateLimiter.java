package dev.angelcorzo.nivo.infrastructure.security.ratelimit;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

/**
 * Distributed token bucket rate limiter backed by an atomic Redis Lua script with a fixed-slot in-memory fallback.
 *
 * <p>
 * When Redis is available, each client key's state is stored in Redis with a TTL exceeding the full refill window so
 * active or exhausted buckets are never evicted or reset early. When Redis is unavailable, requests fall back to a
 * pre-allocated fixed-size striped array of {@link Bucket} instances (zero eviction, O(1) memory, zero global DoS).
 */
@Slf4j
@Component
public class TokenBucketRateLimiter {

  private static final int DEFAULT_FALLBACK_SLOTS = 16_384;
  private static final String KEY_PREFIX = "ratelimit:public:";

  @SuppressWarnings("rawtypes")
  private static final DefaultRedisScript<List> TOKEN_BUCKET_SCRIPT = createTokenBucketScript();

  private final long capacity;
  private final long refillTokensPerMinute;
  private final double refillRatePerMs;
  private final long ttlMs;
  private final StringRedisTemplate redisTemplate;
  private final LongSupplier clockMs;
  private final Bucket[] fallbackSlots;

  /** Creates a rate limiter with default 60 requests/minute, using Redis when configured. */
  @Autowired
  public TokenBucketRateLimiter(final ObjectProvider<StringRedisTemplate> redisTemplateProvider) {
    this(60, 60, DEFAULT_FALLBACK_SLOTS, redisTemplateProvider.getIfAvailable(), System::currentTimeMillis);
  }

  /** Creates an in-memory rate limiter with default 60 requests/minute. */
  public TokenBucketRateLimiter() {
    this(60, 60, DEFAULT_FALLBACK_SLOTS, null, System::currentTimeMillis);
  }

  /** Creates an in-memory rate limiter with custom capacity and refill rate. */
  public TokenBucketRateLimiter(final long capacity, final long refillTokensPerMinute) {
    this(capacity, refillTokensPerMinute, DEFAULT_FALLBACK_SLOTS, null, System::currentTimeMillis);
  }

  /** Creates an in-memory rate limiter with custom capacity, refill rate, and fallback slot count. */
  public TokenBucketRateLimiter(final long capacity, final long refillTokensPerMinute, final int fallbackSlots) {
    this(capacity, refillTokensPerMinute, fallbackSlots, null, System::currentTimeMillis);
  }

  TokenBucketRateLimiter(final long capacity, final long refillTokensPerMinute, final int fallbackSlots,
    final StringRedisTemplate redisTemplate, final LongSupplier clockMs) {
    this.capacity = capacity;
    this.refillTokensPerMinute = refillTokensPerMinute;
    this.refillRatePerMs = (double) refillTokensPerMinute / 60000.0;
    this.ttlMs = Math.max(TimeUnit.MINUTES.toMillis(2),
      (long) Math.ceil(capacity / Math.max(1e-9, this.refillRatePerMs)) + TimeUnit.MINUTES.toMillis(1));
    this.redisTemplate = redisTemplate;
    this.clockMs = clockMs;
    final int slotCount = Math.max(1, fallbackSlots);
    final long now = clockMs.getAsLong();
    this.fallbackSlots = new Bucket[slotCount];
    for (int i = 0; i < slotCount; i++) {
      this.fallbackSlots[i] = new Bucket(capacity, refillTokensPerMinute, now);
    }
  }

  public boolean tryConsume(final String key) {
    final List<Long> redisResult = executeRedisScript(key, 1);
    if (redisResult != null) {
      return redisResult.get(0) == 1L;
    }
    return fallbackSlot(key).tryConsume(clockMs.getAsLong());
  }

  public long getRemainingTokens(final String key) {
    final List<Long> redisResult = executeRedisScript(key, 0);
    if (redisResult != null) {
      return redisResult.get(1);
    }
    return fallbackSlot(key).getAvailableTokens(clockMs.getAsLong());
  }

  public long getSecondsUntilRefill(final String key) {
    final List<Long> redisResult = executeRedisScript(key, 0);
    if (redisResult != null) {
      return redisResult.get(2);
    }
    return fallbackSlot(key).getSecondsUntilRefill(clockMs.getAsLong());
  }

  private Bucket fallbackSlot(final String key) {
    final int index = Math.floorMod(key.hashCode(), this.fallbackSlots.length);
    return this.fallbackSlots[index];
  }

  @SuppressWarnings("unchecked")
  private List<Long> executeRedisScript(final String key, final int requested) {
    if (this.redisTemplate == null) {
      return null;
    }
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
      log.debug("Redis rate-limit fallback triggered for key {}: {}", key, ex.getMessage());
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
    script.setScriptText(
      """
        local key = KEYS[1]
        local capacity = tonumber(ARGV[1])
        local refill_rate = tonumber(ARGV[2])
        local requested = tonumber(ARGV[3])
        local ttl_ms = tonumber(ARGV[4])

        local now_parts = redis.call('TIME')
        local now_ms = tonumber(now_parts[1]) * 1000 + math.floor(tonumber(now_parts[2]) / 1000)

        local data = redis.call('HMGET', key, 'tokens', 'ts')
        local tokens = tonumber(data[1])
        local last_ts = tonumber(data[2])

        if tokens == nil or last_ts == nil then
          tokens = capacity
          last_ts = now_ms
        else
          local delta = math.max(0, now_ms - last_ts)
          tokens = math.min(capacity, tokens + delta * refill_rate)
          last_ts = now_ms
        end

        local allowed = 0
        if requested > 0 then
          if tokens >= requested then
            tokens = tokens - requested
            allowed = 1
          end
          redis.call('HSET', key, 'tokens', tostring(tokens), 'ts', tostring(last_ts))
          redis.call('PEXPIRE', key, ttl_ms)
        end

        local retry_after = 0
        if tokens < 1.0 then
          local missing = 1.0 - tokens
          local ms_needed = math.ceil(missing / refill_rate)
          retry_after = math.max(1, math.floor((ms_needed + 999) / 1000))
        end

        return { allowed, math.floor(tokens), retry_after }
        """);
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
        return 0;
      }
      final double missing = 1.0 - tokens;
      final long msNeeded = (long) Math.ceil(missing / refillRatePerMs);
      return Math.max(1, (msNeeded + 999) / 1000);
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
