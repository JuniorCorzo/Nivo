package dev.angelcorzo.nivo.infrastructure.adapter.cache.repositories;

import dev.angelcorzo.nivo.domain.model.parkinglots.valueobject.ParkingLotsReference;
import dev.angelcorzo.nivo.domain.model.slots.Slots;
import dev.angelcorzo.nivo.domain.model.slots.gateways.SlotsRepository;
import dev.angelcorzo.nivo.domain.model.slots.valueobject.SlotSummary;
import dev.angelcorzo.nivo.infrastructure.adapter.cache.constants.CacheNames;
import dev.angelcorzo.nivo.infrastructure.adapter.cache.eviction.SafeCacheEvictor;
import dev.angelcorzo.nivo.infrastructure.adapter.jpa.slot.SlotsRepositoryAdapter;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

/**
 * Caching decorator for {@link SlotsRepository}.
 */
@Primary
@Repository("cachedSlotsRepositoryAdapter")
@RequiredArgsConstructor
public class CachedSlotsRepositoryAdapter implements SlotsRepository {

  @NonNull
  private final SlotsRepositoryAdapter delegate;
  @NonNull
  private final SafeCacheEvictor cacheEvictor;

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
  public int softDeleteByParkingLotsId(final UUID parkingLotsId) {
    final int deletedCount = this.delegate.softDeleteByParkingLotsId(parkingLotsId);
    evictSlotSummary(parkingLotsId);
    return deletedCount;
  }

  @Override
  public void batchDelete(final List<UUID> ids) {
    final List<UUID> parkingIds = resolveParkingIds(ids);
    this.delegate.batchDelete(ids);
    parkingIds.forEach(this::evictSlotSummary);
  }

  @Override
  public void batchDelete(final List<UUID> ids, final UUID tenantId) {
    final List<UUID> parkingIds = resolveParkingIds(ids);
    this.delegate.batchDelete(ids, tenantId);
    parkingIds.forEach(this::evictSlotSummary);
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

  private void evictSlotSummary(final UUID parkingLotId) {
    if (parkingLotId == null) {
      return;
    }
    this.cacheEvictor.evictAfterCommit(CacheNames.SLOT_SUMMARY, parkingLotId);
  }
}
