package dev.angelcorzo.nivo.infrastructure.security.ratelimit;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * In-memory token bucket rate limiter backed by a bounded Caffeine cache.
 *
 * <p>
 * Each key (such as client IP) gets its own synchronized {@link Bucket} that refills continuously based on elapsed time
 * up to {@code capacity}.
 */
@Component
public class TokenBucketRateLimiter {

  private static final int DEFAULT_MAX_BUCKETS = 10_000;

  private final long capacity;
  private final long refillTokensPerMinute;
  private final int maxBuckets;
  private final Cache<String, Bucket> buckets;

  /** Creates a rate limiter with default 60 requests/minute and 10,000 max buckets. */
  @Autowired
  public TokenBucketRateLimiter() {
    this(60, 60, DEFAULT_MAX_BUCKETS);
  }

  /** Creates a rate limiter with custom capacity/refill rate and default max buckets. */
  public TokenBucketRateLimiter(final long capacity, final long refillTokensPerMinute) {
    this(capacity, refillTokensPerMinute, DEFAULT_MAX_BUCKETS);
  }

  /** Creates a rate limiter with custom capacity, refill rate, and cache size bound. */
  public TokenBucketRateLimiter(final long capacity, final long refillTokensPerMinute, final int maxBuckets) {
    this.capacity = capacity;
    this.refillTokensPerMinute = refillTokensPerMinute;
    this.maxBuckets = maxBuckets;
    this.buckets = Caffeine.newBuilder()
      .expireAfterWrite(2, TimeUnit.MINUTES)
      .maximumSize(maxBuckets)
      .build();
  }

  public boolean tryConsume(final String key) {
    final Bucket existing = this.buckets.getIfPresent(key);
    if (existing != null) {
      return existing.tryConsume();
    }
    if (this.buckets.estimatedSize() >= this.maxBuckets) {
      return false;
    }
    return getOrCreateBucket(key).tryConsume();
  }

  public long getRemainingTokens(final String key) {
    return getOrCreateBucket(key).getAvailableTokens();
  }

  public long getSecondsUntilRefill(final String key) {
    return getOrCreateBucket(key).getSecondsUntilRefill();
  }

  private Bucket getOrCreateBucket(final String key) {
    return this.buckets.get(key, k -> new Bucket(capacity, refillTokensPerMinute));
  }

  private static class Bucket {
    private final long capacity;
    private final double refillRatePerMs;
    private double tokens;
    private long lastRefillTime;

    Bucket(final long capacity, final long refillTokensPerMinute) {
      this.capacity = capacity;
      this.refillRatePerMs = (double) refillTokensPerMinute / 60000.0;
      this.tokens = capacity;
      this.lastRefillTime = System.currentTimeMillis();
    }

    synchronized boolean tryConsume() {
      refill();
      if (tokens >= 1.0) {
        tokens -= 1.0;
        return true;
      }
      return false;
    }

    synchronized long getAvailableTokens() {
      refill();
      return (long) tokens;
    }

    synchronized long getSecondsUntilRefill() {
      refill();
      if (tokens >= 1.0) {
        return 0;
      }
      final double missing = 1.0 - tokens;
      final long msNeeded = (long) Math.ceil(missing / refillRatePerMs);
      return Math.max(1, (msNeeded + 999) / 1000);
    }

    private void refill() {
      final long now = System.currentTimeMillis();
      final long delta = now - lastRefillTime;
      if (delta > 0) {
        tokens = Math.min(capacity, tokens + delta * refillRatePerMs);
        lastRefillTime = now;
      }
    }
  }
}
