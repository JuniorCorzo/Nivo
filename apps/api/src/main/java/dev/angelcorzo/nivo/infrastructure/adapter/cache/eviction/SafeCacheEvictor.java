package dev.angelcorzo.nivo.infrastructure.adapter.cache.eviction;

import dev.angelcorzo.nivo.infrastructure.adapter.cache.constants.CacheNames;
import dev.angelcorzo.nivo.infrastructure.adapter.cache.key.CacheKeyGenerator;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Transaction-aware, failure-tolerant cache eviction helper.
 *
 * <p>
 * Defers programmatic evictions until after transaction commit when a Spring transaction synchronization is active, and
 * absorbs transient Redis errors so cache outages never abort database writes.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SafeCacheEvictor {

  private final CacheManager cacheManager;
  private final CacheKeyGenerator keyGenerator;

  public void evictAfterCommit(final CacheNames cacheName, final Object... params) {
    if (cacheName == null || this.cacheManager == null || this.keyGenerator == null) {
      return;
    }
    final String cacheKey = this.keyGenerator.buildKey(params);
    scheduleEviction(cacheName, cacheKey);
  }

  public void evictForTenantAfterCommit(final CacheNames cacheName, final UUID tenantId, final Object... params) {
    if (cacheName == null || tenantId == null || this.cacheManager == null || this.keyGenerator == null) {
      return;
    }
    final String cacheKey = this.keyGenerator.buildKeyForTenant(tenantId, params);
    scheduleEviction(cacheName, cacheKey);
  }

  public void evictForTenantNow(final CacheNames cacheName, final UUID tenantId, final Object... params) {
    if (cacheName == null || tenantId == null || this.cacheManager == null || this.keyGenerator == null) {
      return;
    }
    final String cacheKey = this.keyGenerator.buildKeyForTenant(tenantId, params);
    evictNow(cacheName, cacheKey);
  }

  private void scheduleEviction(final CacheNames cacheName, final String cacheKey) {
    if (TransactionSynchronizationManager.isSynchronizationActive()) {
      TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
        @Override
        public void afterCommit() {
          evictNow(cacheName, cacheKey);
        }
      });
      return;
    }
    evictNow(cacheName, cacheKey);
  }

  private void evictNow(final CacheNames cacheName, final String cacheKey) {
    if (cacheName == null || cacheKey == null || this.cacheManager == null) {
      return;
    }
    try {
      final Cache cache = this.cacheManager.getCache(cacheName.getCacheName());
      if (cache == null) {
        return;
      }
      cache.evict(cacheKey);
    } catch (final RuntimeException exception) {
      log.warn("Redis EVICT failed for cache='{}', key='{}'. Cause: {}",
        cacheName.getCacheName(), cacheKey, exception.getMessage());
    }
  }
}
