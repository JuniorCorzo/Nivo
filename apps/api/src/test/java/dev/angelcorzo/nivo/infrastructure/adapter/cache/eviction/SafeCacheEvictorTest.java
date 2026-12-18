package dev.angelcorzo.nivo.infrastructure.adapter.cache.eviction;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import dev.angelcorzo.nivo.infrastructure.adapter.cache.constants.CacheNames;
import dev.angelcorzo.nivo.infrastructure.adapter.cache.key.CacheKeyGenerator;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@DisplayName("SafeCacheEvictor Unit Tests")
class SafeCacheEvictorTest {

  private CacheManager cacheManager;
  private CacheKeyGenerator keyGenerator;
  private Cache cache;
  private SafeCacheEvictor evictor;

  @BeforeEach
  void setUp() {
    cacheManager = mock(CacheManager.class);
    keyGenerator = mock(CacheKeyGenerator.class);
    cache = mock(Cache.class);
    evictor = new SafeCacheEvictor(cacheManager, keyGenerator);
  }

  @AfterEach
  void tearDown() {
    if (TransactionSynchronizationManager.isSynchronizationActive()) {
      TransactionSynchronizationManager.clearSynchronization();
    }
  }

  @Test
  @DisplayName("Should evict immediately when no transaction synchronization is active")
  void shouldEvictImmediatelyWhenNoTransactionActive() {
    final UUID parkingId = UUID.randomUUID();
    final String key = "tenant:T1:" + parkingId;
    when(keyGenerator.buildKey(parkingId)).thenReturn(key);
    when(cacheManager.getCache(CacheNames.SLOT_SUMMARY.getCacheName())).thenReturn(cache);

    evictor.evictAfterCommit(CacheNames.SLOT_SUMMARY, parkingId);

    verify(cache).evict(key);
  }

  @Test
  @DisplayName("Should defer eviction until transaction commits when synchronization is active")
  void shouldDeferEvictionUntilCommit() {
    final UUID parkingId = UUID.randomUUID();
    final String key = "tenant:T1:" + parkingId;
    when(keyGenerator.buildKey(parkingId)).thenReturn(key);
    when(cacheManager.getCache(CacheNames.SLOT_SUMMARY.getCacheName())).thenReturn(cache);

    TransactionSynchronizationManager.initSynchronization();
    evictor.evictAfterCommit(CacheNames.SLOT_SUMMARY, parkingId);

    verify(cache, never()).evict(key);

    for (final TransactionSynchronization sync : TransactionSynchronizationManager.getSynchronizations()) {
      sync.afterCommit();
    }

    verify(cache).evict(key);
  }

  @Test
  @DisplayName("Should not evict when active transaction rolls back")
  void shouldNotEvictWhenTransactionRollsBack() {
    final UUID tenantId = UUID.randomUUID();
    final UUID parkingId = UUID.randomUUID();
    final String key = "tenant:" + tenantId + ":" + parkingId;
    when(keyGenerator.buildKeyForTenant(tenantId, parkingId)).thenReturn(key);
    when(cacheManager.getCache(CacheNames.SLOT_SUMMARY.getCacheName())).thenReturn(cache);

    TransactionSynchronizationManager.initSynchronization();
    evictor.evictForTenantAfterCommit(CacheNames.SLOT_SUMMARY, tenantId, parkingId);

    for (final TransactionSynchronization sync : TransactionSynchronizationManager.getSynchronizations()) {
      sync.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
    }

    verify(cache, never()).evict(key);
  }

  @Test
  @DisplayName("Should swallow Redis RuntimeException during eviction to avoid breaking DB writes")
  void shouldSwallowRedisExceptionDuringEviction() {
    final UUID tenantId = UUID.randomUUID();
    final UUID parkingId = UUID.randomUUID();
    final String key = "tenant:" + tenantId + ":" + parkingId;
    when(keyGenerator.buildKeyForTenant(tenantId, parkingId)).thenReturn(key);
    when(cacheManager.getCache(CacheNames.SLOT_SUMMARY.getCacheName())).thenReturn(cache);
    doThrow(new RuntimeException("Redis connection refused")).when(cache).evict(key);

    assertThatCode(() -> evictor.evictForTenantNow(CacheNames.SLOT_SUMMARY, tenantId, parkingId))
      .doesNotThrowAnyException();

    verify(cache).evict(key);
  }

  @Test
  @DisplayName("Should fail fast when required dependencies are null")
  void shouldFailFastWhenDependenciesNull() {
    assertThatThrownBy(() -> new SafeCacheEvictor(null, keyGenerator))
      .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> new SafeCacheEvictor(cacheManager, null))
      .isInstanceOf(NullPointerException.class);
  }

  @Test
  @DisplayName("Should skip eviction safely when cacheName, tenantId, or generated key is null/blank")
  void shouldSkipSafelyWhenArgumentsNullOrBlank() {
    final UUID parkingId = UUID.randomUUID();
    when(keyGenerator.buildKey(parkingId)).thenReturn("   ");

    assertThatCode(() -> {
      evictor.evictAfterCommit(null, parkingId);
      evictor.evictForTenantAfterCommit(CacheNames.RATES, null, parkingId);
      evictor.evictForTenantNow(CacheNames.RATES, null, parkingId);
      evictor.evictAfterCommit(CacheNames.RATES, parkingId);
    }).doesNotThrowAnyException();

    verifyNoInteractions(cacheManager);
  }
}
