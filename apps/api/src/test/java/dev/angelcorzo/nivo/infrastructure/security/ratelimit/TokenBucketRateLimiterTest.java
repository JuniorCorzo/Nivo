package dev.angelcorzo.nivo.infrastructure.security.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

class TokenBucketRateLimiterTest {

  @Test
  @DisplayName("Token Bucket: 60 peticiones consecutivas pasan, la 61 es rechazada con HTTP 429")
  void shouldAllow60RequestsAndReject61st() {
    final TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(60, 60);
    final String clientIp = "192.168.1.100";

    for (int i = 0; i < 60; i++) {
      assertThat(limiter.tryConsume(clientIp)).isTrue();
    }
    assertThat(limiter.tryConsume(clientIp)).isFalse();
    assertThat(limiter.getRemainingTokens(clientIp)).isEqualTo(0);
    assertThat(limiter.getSecondsUntilRefill(clientIp)).isGreaterThan(0);
  }

  @Test
  @DisplayName("Token Bucket: buckets aislados por cliente y por colisión de hash")
  void shouldIsolateBucketsForDifferentClientsIncludingHashCollisions() {
    final TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(5, 5);
    final String key1 = "Aa";
    final String key2 = "BB";

    assertThat(key1.hashCode()).isEqualTo(key2.hashCode());

    for (int i = 0; i < 5; i++) {
      assertThat(limiter.consume(key1).allowed()).isTrue();
    }
    assertThat(limiter.consume(key1).allowed()).isFalse();
    assertThat(limiter.consume(key2).allowed()).isTrue();
  }

  @Test
  @DisplayName("Token Bucket: acceso concurrente sin bloqueos de monitor global")
  void shouldHandleConcurrentRequestsSafely() throws InterruptedException {
    final TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(100, 100);
    final int threadCount = 20;
    final int requestsPerThread = 5;
    final ExecutorService executor = Executors.newFixedThreadPool(threadCount);
    final CountDownLatch latch = new CountDownLatch(1);
    final AtomicInteger successfulConsumes = new AtomicInteger(0);

    for (int i = 0; i < threadCount; i++) {
      final String clientIp = "10.0.0." + i;
      executor.submit(() -> {
        try {
          latch.await();
          for (int j = 0; j < requestsPerThread; j++) {
            if (limiter.tryConsume(clientIp)) {
              successfulConsumes.incrementAndGet();
            }
          }
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
        }
      });
    }

    latch.countDown();
    executor.shutdown();
    assertThat(executor.awaitTermination(5, TimeUnit.SECONDS)).isTrue();
    assertThat(successfulConsumes.get()).isEqualTo(threadCount * requestsPerThread);
  }

  @Test
  @DisplayName("Token Bucket: bucket activo/agotado no se resetea tras 2+ minutos de tráfico continuo")
  void shouldNotResetActiveExhaustedBucketAfterTwoMinutes() {
    final AtomicLong nowMs = new AtomicLong(1_000_000L);
    final TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(60, 60, 16_384, null, nowMs::get, 3, 30_000L);
    final String attackerIp = "203.0.113.10";

    for (int i = 0; i < 60; i++) {
      assertThat(limiter.tryConsume(attackerIp)).isTrue();
    }
    assertThat(limiter.tryConsume(attackerIp)).isFalse();

    for (int step = 0; step < 5; step++) {
      nowMs.addAndGet(30_000L);
      int allowedInStep = 0;
      for (int req = 0; req < 60; req++) {
        if (limiter.tryConsume(attackerIp)) {
          allowedInStep++;
        }
      }
      assertThat(allowedInStep).isEqualTo(30);
    }
  }

  @Test
  @DisplayName("Token Bucket: consume() ejecuta una sola llamada Lua en Redis")
  @SuppressWarnings("unchecked")
  void shouldExecuteSingleAtomicLuaScriptInRedisPerConsume() {
    final StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
    final TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(60, 60, 10_000, redisTemplate,
      System::currentTimeMillis, 3, 30_000L);

    when(redisTemplate.execute(any(RedisScript.class), eq(List.of("ratelimit:public:203.0.113.10")), anyString(),
      anyString(), eq("1"), anyString())).thenReturn(List.of(1L, 59L, 0L)).thenReturn(List.of(0L, 0L, 12L));

    final RateLimitDecision allowedDecision = limiter.consume("203.0.113.10");
    assertThat(allowedDecision.allowed()).isTrue();
    assertThat(allowedDecision.backendUnavailable()).isFalse();
    assertThat(allowedDecision.remainingTokens()).isEqualTo(59L);
    assertThat(allowedDecision.retryAfterSeconds()).isEqualTo(0L);

    final RateLimitDecision rejectedDecision = limiter.consume("203.0.113.10");
    assertThat(rejectedDecision.allowed()).isFalse();
    assertThat(rejectedDecision.backendUnavailable()).isFalse();
    assertThat(rejectedDecision.remainingTokens()).isEqualTo(0L);
    assertThat(rejectedDecision.retryAfterSeconds()).isEqualTo(12L);

    verify(redisTemplate, times(2)).execute(any(RedisScript.class),
      eq(List.of("ratelimit:public:203.0.113.10")), anyString(), anyString(), eq("1"), anyString());
  }

  @Test
  @DisplayName("Token Bucket: falla cerrado (backendUnavailable) cuando Redis falla sin otorgar bucket local")
  @SuppressWarnings("unchecked")
  void shouldFailClosedWhenRedisFails() {
    final StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
    when(redisTemplate.execute(any(RedisScript.class), any(), anyString(), anyString(), anyString(), anyString()))
      .thenThrow(new QueryTimeoutException("Redis timeout"));

    final AtomicLong nowMs = new AtomicLong(1_000_000L);
    final TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(2, 2, 10_000, redisTemplate,
      nowMs::get, 3, 30_000L);

    final RateLimitDecision decision = limiter.consume("203.0.113.99");
    assertThat(decision.allowed()).isFalse();
    assertThat(decision.backendUnavailable()).isTrue();
    assertThat(decision.retryAfterSeconds()).isGreaterThanOrEqualTo(1L);
  }

  @Test
  @DisplayName("Token Bucket: circuit breaker abre tras umbral de fallos, omite Redis y cierra al recuperarse")
  @SuppressWarnings("unchecked")
  void shouldOpenCircuitBreakerAndRecoverAfterOpenDuration() {
    final StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
    when(redisTemplate.execute(any(RedisScript.class), any(), anyString(), anyString(), anyString(), anyString()))
      .thenThrow(new QueryTimeoutException("Redis timeout"))
      .thenThrow(new QueryTimeoutException("Redis timeout"))
      .thenThrow(new QueryTimeoutException("Redis timeout"))
      .thenReturn(List.of(1L, 59L, 0L));

    final AtomicLong nowMs = new AtomicLong(1_000_000L);
    final TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(60, 60, 10_000, redisTemplate,
      nowMs::get, 3, 30_000L);

    for (int i = 0; i < 3; i++) {
      final RateLimitDecision decision = limiter.consume("203.0.113.10");
      assertThat(decision.backendUnavailable()).isTrue();
    }

    // Circuit is now open: subsequent calls must bypass Redis immediately
    final RateLimitDecision openDecision = limiter.consume("203.0.113.11");
    assertThat(openDecision.backendUnavailable()).isTrue();
    assertThat(openDecision.allowed()).isFalse();
    verify(redisTemplate, times(3)).execute(any(RedisScript.class), any(), anyString(), anyString(), anyString(),
      anyString());

    // Advance clock past openDurationMs: half-open probe hits Redis and succeeds
    nowMs.addAndGet(30_001L);
    final RateLimitDecision recoveredDecision = limiter.consume("203.0.113.10");
    assertThat(recoveredDecision.allowed()).isTrue();
    assertThat(recoveredDecision.backendUnavailable()).isFalse();
    assertThat(recoveredDecision.remainingTokens()).isEqualTo(59L);
    verify(redisTemplate, times(4)).execute(any(RedisScript.class), any(), anyString(), anyString(), anyString(),
      anyString());
  }

  @Test
  @DisplayName("Token Bucket: key churn en modo local no evicta buckets agotados")
  void shouldNotEvictExhaustedBucketUnderKeyChurn() {
    final AtomicLong nowMs = new AtomicLong(1_000_000L);
    final TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(2, 2, 5, null, nowMs::get, 3, 30_000L);
    final String attackerIp = "203.0.113.200";

    assertThat(limiter.consume(attackerIp).allowed()).isTrue();
    assertThat(limiter.consume(attackerIp).allowed()).isTrue();
    assertThat(limiter.consume(attackerIp).allowed()).isFalse();

    for (int i = 0; i < 10; i++) {
      limiter.consume("198.51.100." + i);
    }

    final RateLimitDecision attackerDecision = limiter.consume(attackerIp);
    assertThat(attackerDecision.allowed()).isFalse();
    assertThat(attackerDecision.backendUnavailable()).isFalse();

    final RateLimitDecision newClientDecision = limiter.consume("198.51.100.99");
    assertThat(newClientDecision.allowed()).isFalse();
    assertThat(newClientDecision.backendUnavailable()).isTrue();
  }

  @Test
  @DisplayName("Token Bucket: admisión concurrente en modo local respeta capacidad=1 por clave")
  void shouldEnforceCapacityOneUnderConcurrentLocalAdmissions() throws InterruptedException {
    final AtomicLong nowMs = new AtomicLong(1_000_000L);
    final TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(1, 1, 2, null, nowMs::get, 3, 30_000L);
    final int threads = 16;
    final ExecutorService executor = Executors.newFixedThreadPool(threads);
    final CountDownLatch latch = new CountDownLatch(1);
    final AtomicInteger allowedForTargetKey = new AtomicInteger(0);
    final AtomicInteger allowedForSecondKey = new AtomicInteger(0);

    for (int i = 0; i < threads; i++) {
      final String key = i < 8 ? "203.0.113.50" : "203.0.113.51";
      executor.submit(() -> {
        try {
          latch.await();
          final RateLimitDecision decision = limiter.consume(key);
          if ("203.0.113.50".equals(key) && decision.allowed()) {
            allowedForTargetKey.incrementAndGet();
          } else if ("203.0.113.51".equals(key) && decision.allowed()) {
            allowedForSecondKey.incrementAndGet();
          }
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
        }
      });
    }

    latch.countDown();
    executor.shutdown();
    assertThat(executor.awaitTermination(5, TimeUnit.SECONDS)).isTrue();
    assertThat(allowedForTargetKey.get()).isEqualTo(1);
    assertThat(allowedForSecondKey.get()).isEqualTo(1);
  }
}
