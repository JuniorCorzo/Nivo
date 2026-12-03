package dev.angelcorzo.nivo.infrastructure.security.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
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
  @DisplayName("Token Bucket: buckets aislados por cliente")
  void shouldIsolateBucketsForDifferentClients() {
    final TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(5, 5);
    final String ip1 = "10.0.0.1";
    final String ip2 = "10.0.0.2";

    for (int i = 0; i < 5; i++) {
      assertThat(limiter.tryConsume(ip1)).isTrue();
    }
    assertThat(limiter.tryConsume(ip1)).isFalse();
    assertThat(limiter.tryConsume(ip2)).isTrue();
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
    final TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(60, 60, 16_384, null, nowMs::get);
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
  @DisplayName("Token Bucket: ejecuta script Lua atómico en Redis para consumir e inspeccionar")
  @SuppressWarnings("unchecked")
  void shouldExecuteAtomicLuaScriptInRedis() {
    final StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
    final TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(60, 60, 16_384, redisTemplate,
      System::currentTimeMillis);

    when(redisTemplate.execute(any(RedisScript.class), eq(List.of("ratelimit:public:203.0.113.10")), anyString(),
      anyString(), eq("1"), anyString())).thenReturn(List.of(1L, 59L, 0L)).thenReturn(List.of(0L, 0L, 12L));
    when(redisTemplate.execute(any(RedisScript.class), eq(List.of("ratelimit:public:203.0.113.10")), anyString(),
      anyString(), eq("0"), anyString())).thenReturn(List.of(0L, 0L, 12L));

    assertThat(limiter.tryConsume("203.0.113.10")).isTrue();
    assertThat(limiter.tryConsume("203.0.113.10")).isFalse();
    assertThat(limiter.getRemainingTokens("203.0.113.10")).isEqualTo(0L);
    assertThat(limiter.getSecondsUntilRefill("203.0.113.10")).isEqualTo(12L);

    verify(redisTemplate, org.mockito.Mockito.times(4)).execute(any(RedisScript.class),
      eq(List.of("ratelimit:public:203.0.113.10")), anyString(), anyString(), anyString(), anyString());
  }

  @Test
  @DisplayName("Token Bucket: hace fallback a slots fijos en memoria cuando Redis falla")
  @SuppressWarnings("unchecked")
  void shouldFallbackToFixedSlotsWhenRedisFails() {
    final StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
    when(redisTemplate.execute(any(RedisScript.class), any(), anyString(), anyString(), anyString(), anyString()))
      .thenThrow(new QueryTimeoutException("Redis timeout"));

    final TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(2, 2, 16_384, redisTemplate,
      System::currentTimeMillis);

    assertThat(limiter.tryConsume("203.0.113.99")).isTrue();
    assertThat(limiter.tryConsume("203.0.113.99")).isTrue();
    assertThat(limiter.tryConsume("203.0.113.99")).isFalse();
  }

  @Test
  @DisplayName("Token Bucket: key churn no evicta buckets agotados ni bloquea clientes legítimos")
  void shouldNotEvictExhaustedBucketOrCauseGlobalDosUnderKeyChurn() {
    final AtomicLong nowMs = new AtomicLong(1_000_000L);
    final TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(60, 60, 16_384, null, nowMs::get);
    final String attackerIp = "203.0.113.200";

    for (int i = 0; i < 60; i++) {
      assertThat(limiter.tryConsume(attackerIp)).isTrue();
    }
    assertThat(limiter.tryConsume(attackerIp)).isFalse();

    for (int i = 0; i < 500; i++) {
      limiter.tryConsume("198.51.100." + i);
    }

    assertThat(limiter.tryConsume(attackerIp)).isFalse();
    assertThat(limiter.tryConsume("192.0.2.50")).isTrue();
  }
}
