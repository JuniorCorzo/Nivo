package dev.angelcorzo.nivo.infrastructure.adapter.cache.repositories;

import dev.angelcorzo.nivo.domain.model.parkinglots.valueobject.ParkingLotsReference;
import dev.angelcorzo.nivo.domain.model.slots.Slots;
import dev.angelcorzo.nivo.domain.model.slots.gateways.SlotsRepository;
import dev.angelcorzo.nivo.domain.model.slots.valueobject.SlotSummary;
import dev.angelcorzo.nivo.infrastructure.adapter.cache.constants.CacheNames;
import dev.angelcorzo.nivo.infrastructure.adapter.cache.key.CacheKeyGenerator;
import dev.angelcorzo.nivo.infrastructure.adapter.jpa.slot.SlotsRepositoryAdapter;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Caching decorator for {@link SlotsRepository}.
 */
@Primary
@Repository("cachedSlotsRepositoryAdapter")
@RequiredArgsConstructor
public class CachedSlotsRepositoryAdapter implements SlotsRepository {

  private final SlotsRepositoryAdapter delegate;
  private final CacheManager cacheManager;
  private final CacheKeyGenerator keyGenerator;

  @Override
  @Cacheable(value = CacheNames.SLOT_SUMMARY_KEY, keyGenerator = "cacheKeyGenerator")
  public List<SlotSummary> findAllSummaryByParkingLotsId(final UUID parkingLotsId) {
    return this.delegate.findAllSummaryByParkingLotsId(parkingLotsId);
  }

  @Override
  public Optional<Slots> findById(final UUID id) {
    return this.delegate.findById(id);
  }

  @Override
  public Slots save(final Slots entity) {
    final Slots saved = this.delegate.save(entity);
    if (entity != null && entity.getParking() != null) {
      evictSlotSummary(entity.getParking().id());
    }
    return saved;
  }

  @Override
  public List<Slots> saveAll(final List<Slots> slots) {
    final List<Slots> saved = this.delegate.saveAll(slots);
    evictSlotSummariesForSlots(slots);
    return saved;
  }

  @Override
  public List<Slots> saveAllEntities(final List<Slots> slots) {
    final List<Slots> saved = this.delegate.saveAllEntities(slots);
    evictSlotSummariesForSlots(slots);
    return saved;
  }

  @Override
  @CacheEvict(value = CacheNames.SLOT_SUMMARY_KEY, keyGenerator = "cacheKeyGenerator")
  public int softDeleteByParkingLotsId(final UUID parkingLotsId) {
    return this.delegate.softDeleteByParkingLotsId(parkingLotsId);
  }

  @Override
  public void batchDelete(final List<UUID> ids) {
    final List<UUID> parkingIds = resolveParkingIds(ids);
    this.delegate.batchDelete(ids);
    evictParkingIdsAfterCommit(parkingIds);
  }

  @Override
  public void batchDelete(final List<UUID> ids, final UUID tenantId) {
    final List<UUID> parkingIds = resolveParkingIds(ids);
    this.delegate.batchDelete(ids, tenantId);
    evictParkingIdsAfterCommit(parkingIds);
  }

  @Override
  public List<Slots> findAllById(final List<UUID> ids) {
    return this.delegate.findAllById(ids);
  }

  @Override
  public List<Slots> findAllByIdInAndTenantId(final List<UUID> ids, final UUID tenantId) {
    return this.delegate.findAllByIdInAndTenantId(ids, tenantId);
  }

  @Override
  public List<Slots> findAllByParkingLotsId(final UUID parkingLotsId) {
    return this.delegate.findAllByParkingLotsId(parkingLotsId);
  }

  @Override
  public List<Slots> findAllByParkingLotsIdAndZoneAndPrefix(final UUID parkingLotsId, final String zone,
    final String prefix) {
    return this.delegate.findAllByParkingLotsIdAndZoneAndPrefix(parkingLotsId, zone, prefix);
  }

  @Override
  public Slots getReferenceById(final UUID id) {
    return this.delegate.getReferenceById(id);
  }

  @Override
  public Boolean existsById(final UUID id) {
    return this.delegate.existsById(id);
  }

  private void evictSlotSummariesForSlots(final List<Slots> slots) {
    if (slots == null || slots.isEmpty()) {
      return;
    }
    slots.stream()
      .map(Slots::getParking)
      .filter(Objects::nonNull)
      .map(ParkingLotsReference::id)
      .filter(Objects::nonNull)
      .distinct()
      .forEach(this::evictSlotSummary);
  }

  private List<UUID> resolveParkingIds(final List<UUID> ids) {
    if (ids == null || ids.isEmpty()) {
      return List.of();
    }
    return this.delegate.findAllById(ids)
      .stream()
      .map(Slots::getParking)
      .filter(Objects::nonNull)
      .map(ParkingLotsReference::id)
      .filter(Objects::nonNull)
      .distinct()
      .toList();
  }

  private void evictParkingIdsAfterCommit(final List<UUID> parkingIds) {
    if (parkingIds.isEmpty()) {
      return;
    }
    if (TransactionSynchronizationManager.isSynchronizationActive()) {
      TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
        @Override
        public void afterCommit() {
          parkingIds.forEach(CachedSlotsRepositoryAdapter.this::evictSlotSummary);
        }
      });
    } else {
      parkingIds.forEach(this::evictSlotSummary);
    }
  }

  private void evictSlotSummary(final UUID parkingLotId) {
    if (parkingLotId == null || this.cacheManager == null || this.keyGenerator == null) {
      return;
    }
    final Cache cache = this.cacheManager.getCache(CacheNames.SLOT_SUMMARY.getCacheName());
    if (cache == null) {
      return;
    }
    cache.evict(this.keyGenerator.buildKey(parkingLotId));
  }
}
