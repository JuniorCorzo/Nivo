package dev.angelcorzo.nivo.infrastructure.security.ratelimit;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * In-memory token bucket rate limiter backed by a bounded {@link ConcurrentHashMap}.
 *
 * <p>
 * Each key (such as client IP) gets its own synchronized {@link Bucket} that refills continuously based on elapsed time
 * up to {@code capacity}. Active or exhausted buckets are never expired or evicted; only idle, fully refilled buckets
 * are reclaimed when the admission cap is reached.
 */
@Component
public class TokenBucketRateLimiter {

  private static final int DEFAULT_MAX_BUCKETS = 10_000;
  private static final long IDLE_EVICTION_MS = TimeUnit.MINUTES.toMillis(5);

  private final long capacity;
  private final long refillTokensPerMinute;
  private final int maxBuckets;
  private final LongSupplier clockMs;
  private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();
  private final Object admissionLock = new Object();

  /** Creates a rate limiter with default 60 requests/minute and 10,000 max buckets. */
  @Autowired
  public TokenBucketRateLimiter() {
    this(60, 60, DEFAULT_MAX_BUCKETS);
  }

  /** Creates a rate limiter with custom capacity/refill rate and default max buckets. */
  public TokenBucketRateLimiter(final long capacity, final long refillTokensPerMinute) {
    this(capacity, refillTokensPerMinute, DEFAULT_MAX_BUCKETS);
  }

  /** Creates a rate limiter with custom capacity, refill rate, and bucket admission bound. */
  public TokenBucketRateLimiter(final long capacity, final long refillTokensPerMinute, final int maxBuckets) {
    this(capacity, refillTokensPerMinute, maxBuckets, System::currentTimeMillis);
  }

  TokenBucketRateLimiter(final long capacity, final long refillTokensPerMinute, final int maxBuckets,
    final LongSupplier clockMs) {
    this.capacity = capacity;
    this.refillTokensPerMinute = refillTokensPerMinute;
    this.maxBuckets = maxBuckets;
    this.clockMs = clockMs;
  }

  public boolean tryConsume(final String key) {
    final long now = clockMs.getAsLong();
    final Bucket existing = this.buckets.get(key);
    if (existing != null) {
      return existing.tryConsume(now);
    }

    final Bucket bucket;
    synchronized (this.admissionLock) {
      final Bucket raced = this.buckets.get(key);
      if (raced != null) {
        bucket = raced;
      } else {
        if (this.buckets.size() >= this.maxBuckets) {
          evictIdleFullBuckets(now);
          if (this.buckets.size() >= this.maxBuckets) {
            evictOldestNonExhaustedBucket(now);
          }
          if (this.buckets.size() >= this.maxBuckets) {
            return false;
          }
        }
        bucket = new Bucket(capacity, refillTokensPerMinute, now);
        this.buckets.put(key, bucket);
      }
    }
    return bucket.tryConsume(now);
  }

  public long getRemainingTokens(final String key) {
    final Bucket bucket = this.buckets.get(key);
    return bucket != null ? bucket.getAvailableTokens(clockMs.getAsLong()) : 0L;
  }

  public long getSecondsUntilRefill(final String key) {
    final Bucket bucket = this.buckets.get(key);
    if (bucket != null) {
      return bucket.getSecondsUntilRefill(clockMs.getAsLong());
    }
    return Math.max(1L, (long) Math.ceil(60.0 / Math.max(1L, refillTokensPerMinute)));
  }

  private void evictIdleFullBuckets(final long now) {
    final Iterator<Map.Entry<String, Bucket>> it = this.buckets.entrySet().iterator();
    while (it.hasNext()) {
      final Map.Entry<String, Bucket> entry = it.next();
      if (entry.getValue().isIdleAndFull(now, IDLE_EVICTION_MS)) {
        it.remove();
      }
    }
  }

  private void evictOldestNonExhaustedBucket(final long now) {
    String oldestKey = null;
    long oldestAccess = Long.MAX_VALUE;
    for (final Map.Entry<String, Bucket> entry : this.buckets.entrySet()) {
      final Bucket candidate = entry.getValue();
      if (!candidate.isExhausted(now)) {
        final long access = candidate.getLastAccessTime();
        if (access < oldestAccess) {
          oldestAccess = access;
          oldestKey = entry.getKey();
        }
      }
    }
    if (oldestKey != null) {
      this.buckets.remove(oldestKey);
    }
  }

  private static class Bucket {
    private final long capacity;
    private final double refillRatePerMs;
    private double tokens;
    private long lastRefillTime;
    private long lastAccessTime;

    Bucket(final long capacity, final long refillTokensPerMinute, final long now) {
      this.capacity = capacity;
      this.refillRatePerMs = (double) refillTokensPerMinute / 60000.0;
      this.tokens = capacity;
      this.lastRefillTime = now;
      this.lastAccessTime = now;
    }

    synchronized boolean tryConsume(final long now) {
      this.lastAccessTime = now;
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

    synchronized boolean isIdleAndFull(final long now, final long idleMs) {
      refill(now);
      return (now - lastAccessTime) >= idleMs && tokens >= capacity;
    }

    synchronized boolean isExhausted(final long now) {
      refill(now);
      return tokens < 1.0;
    }

    synchronized long getLastAccessTime() {
      return lastAccessTime;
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
