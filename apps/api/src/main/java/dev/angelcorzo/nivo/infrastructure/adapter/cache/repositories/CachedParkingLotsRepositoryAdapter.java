package dev.angelcorzo.nivo.infrastructure.adapter.cache.repositories;

import dev.angelcorzo.nivo.domain.model.parkinglots.ParkingLotListItem;
import dev.angelcorzo.nivo.domain.model.parkinglots.ParkingLots;
import dev.angelcorzo.nivo.domain.model.parkinglots.gateways.ParkingLotsRepository;
import dev.angelcorzo.nivo.infrastructure.adapter.cache.constants.CacheNames;
import dev.angelcorzo.nivo.infrastructure.adapter.cache.eviction.SafeCacheEvictor;
import dev.angelcorzo.nivo.infrastructure.adapter.jpa.parkinglots.ParkingLotsRepositoryAdapter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

/**
 * Caching decorator for {@link ParkingLotsRepository}.
 *
 * <p>
 * Transparently wraps {@link ParkingLotsRepositoryAdapter} to provide multi-tenant Redis caching and reactive
 * post-commit invalidation while preserving pure JPA separation.
 */
@Primary
@Repository("cachedParkingLotsRepositoryAdapter")
@RequiredArgsConstructor
public class CachedParkingLotsRepositoryAdapter implements ParkingLotsRepository {

  private final ParkingLotsRepositoryAdapter delegate;
  private final SafeCacheEvictor cacheEvictor;

  @Override
  @Cacheable(value = CacheNames.PARKING_LOTS_KEY, keyGenerator = "cacheKeyGenerator")
  public Optional<ParkingLots> findById(final UUID id) {
    return this.delegate.findById(id);
  }

  @Override
  @Cacheable(value = CacheNames.PARKING_LOTS_LIST_KEY, keyGenerator = "cacheKeyGenerator")
  public List<ParkingLotListItem> findByTenantId(final UUID tenantId) {
    return this.delegate.findByTenantId(tenantId);
  }

  @Override
  public ParkingLots getReferenceById(final UUID id) {
    return this.delegate.getReferenceById(id);
  }

  @Override
  public Boolean existsById(final UUID id) {
    return this.delegate.existsById(id);
  }

  @Override
  public ParkingLots save(final ParkingLots parkingLots) {
    final ParkingLots saved = this.delegate.save(parkingLots);
    if (saved == null) {
      return null;
    }
    evictParkingLotCaches(saved);
    return saved;
  }

  @Override
  public void delete(final ParkingLots parkingLots) {
    if (parkingLots == null) {
      return;
    }
    this.delegate.delete(parkingLots);
    evictParkingLotCaches(parkingLots);
  }

  private void evictParkingLotCaches(final ParkingLots parkingLots) {
    if (this.cacheEvictor == null) {
      return;
    }
    final UUID parkingId = parkingLots.getId();
    final UUID tenantId = parkingLots.getTenant() != null ? parkingLots.getTenant().id() : null;

    if (tenantId != null) {
      if (parkingId != null) {
        this.cacheEvictor.evictForTenantAfterCommit(CacheNames.PARKING_LOTS, tenantId, parkingId);
      }
      this.cacheEvictor.evictForTenantAfterCommit(CacheNames.PARKING_LOTS_LIST, tenantId, tenantId);
      return;
    }

    if (parkingId != null) {
      this.cacheEvictor.evictAfterCommit(CacheNames.PARKING_LOTS, parkingId);
    }
  }
}
