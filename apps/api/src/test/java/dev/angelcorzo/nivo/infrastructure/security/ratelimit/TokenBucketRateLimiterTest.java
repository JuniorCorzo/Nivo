package dev.angelcorzo.nivo.infrastructure.security.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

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
  @DisplayName("Token Bucket: saturación de claves no evicta ni reinicia buckets agotados")
  void shouldNotResetExhaustedBucketWhenCacheIsFull() {
    final TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(2, 2, 2);
    assertThat(limiter.tryConsume("attacker-1")).isTrue();
    assertThat(limiter.tryConsume("attacker-1")).isTrue();
    assertThat(limiter.tryConsume("attacker-1")).isFalse();

    assertThat(limiter.tryConsume("other-ip")).isTrue();
    // other-ip is non-exhausted, so churn-ip evicts other-ip while attacker-1 (exhausted) remains throttled
    assertThat(limiter.tryConsume("churn-ip")).isTrue();
    assertThat(limiter.tryConsume("attacker-1")).isFalse();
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
    final TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(60, 60, 100, nowMs::get);
    final String attackerIp = "203.0.113.10";

    for (int i = 0; i < 60; i++) {
      assertThat(limiter.tryConsume(attackerIp)).isTrue();
    }
    assertThat(limiter.tryConsume(attackerIp)).isFalse();

    // Advance 150 seconds in 30s steps while continuously hitting the endpoint
    for (int step = 0; step < 5; step++) {
      nowMs.addAndGet(30_000L);
      // At 60 tokens/min, 30s refills 30 tokens, never a fresh 60-token burst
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
  @DisplayName("Token Bucket: métodos de lectura no evictan buckets agotados ni insertan nuevas claves")
  void shouldNotBypassCapOrEvictOnReadMethods() {
    final AtomicLong nowMs = new AtomicLong(1_000_000L);
    final TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(2, 2, 2, nowMs::get);

    assertThat(limiter.tryConsume("attacker-1")).isTrue();
    assertThat(limiter.tryConsume("attacker-1")).isTrue();
    assertThat(limiter.tryConsume("attacker-1")).isFalse();
    assertThat(limiter.tryConsume("attacker-2")).isTrue();
    assertThat(limiter.tryConsume("attacker-2")).isTrue();

    assertThat(limiter.tryConsume("churn-ip")).isFalse();
    assertThat(limiter.getRemainingTokens("churn-ip")).isZero();
    assertThat(limiter.getSecondsUntilRefill("churn-ip")).isGreaterThan(0);
    assertThat(limiter.tryConsume("attacker-1")).isFalse();
  }

  @Test
  @DisplayName("Token Bucket: admite cliente nuevo desalojando el bucket no agotado más antiguo")
  void shouldAdmitNewClientWhenTableIsFullOfNonExhaustedBuckets() {
    final AtomicLong nowMs = new AtomicLong(1_000_000L);
    final TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(60, 60, 2, nowMs::get);

    assertThat(limiter.tryConsume("churn-1")).isTrue();
    nowMs.addAndGet(1_000L);
    assertThat(limiter.tryConsume("churn-2")).isTrue();
    nowMs.addAndGet(10_000L);

    assertThat(limiter.tryConsume("legit-client")).isTrue();
  }

  @Test
  @DisplayName("Token Bucket: buckets inactivos y recargados por completo sí se reclaman")
  void shouldReclaimIdleFullBucketsWhenAtCapacity() {
    final AtomicLong nowMs = new AtomicLong(1_000_000L);
    final TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(2, 60, 2, nowMs::get);

    assertThat(limiter.tryConsume("ip-1")).isTrue();
    assertThat(limiter.tryConsume("ip-1")).isTrue();
    assertThat(limiter.tryConsume("ip-2")).isTrue();
    assertThat(limiter.tryConsume("ip-2")).isTrue();
    assertThat(limiter.tryConsume("ip-3")).isFalse();

    // Advance 5 minutes with no traffic -> buckets refill to full capacity and become idle
    nowMs.addAndGet(TimeUnit.MINUTES.toMillis(5));

    assertThat(limiter.tryConsume("ip-3")).isTrue();
  }
}
