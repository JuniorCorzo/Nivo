package dev.angelcorzo.nivo.domain.usecase.slot;

import dev.angelcorzo.nivo.domain.model.parkinglots.ParkingLots;
import dev.angelcorzo.nivo.domain.model.slots.Slots;
import dev.angelcorzo.nivo.domain.model.slots.enums.SlotType;
import dev.angelcorzo.nivo.domain.model.slots.gateways.SlotsRepository;
import dev.angelcorzo.nivo.domain.model.slots.mappers.SlotMapper;
import dev.angelcorzo.nivo.domain.model.slots.valueobject.CreatedSlots;
import dev.angelcorzo.nivo.domain.model.tenants.Tenants;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

/**
 * Reconciles a parking lot's slot groups (keyed by {@code type}, {@code prefix}, and {@code zone}) against desired
 * counts by creating missing groups, expanding undersized groups, and deleting the newest excess slots from oversized
 * groups.
 */
@RequiredArgsConstructor
public class BatchUpsertSlotsUseCase {
  private final SlotsRepository slotsRepository;
  private final BatchPersistSlotsUseCase batchPersistSlotsUseCase;

  /**
   * Synchronizes slot groups for {@code parking} under {@code tenant} to match the desired {@code incoming}
   * definitions.
   *
   * @param incoming
   *          desired slot group specifications
   * @param parking
   *          target parking lot aggregate
   * @param tenant
   *          owning tenant
   */
  public void execute(List<CreatedSlots> incoming, ParkingLots parking, Tenants tenant) {
    Map<GroupKey, List<Slots>> existingByGroup = this.loadExistingGroups(parking);
    this.createNewGroups(incoming, existingByGroup, parking, tenant);
    this.expandGroups(incoming, existingByGroup, parking, tenant);
    this.shrinkGroups(incoming, existingByGroup, tenant);
  }

  private Map<GroupKey, List<Slots>> loadExistingGroups(ParkingLots parking) {
    return this.slotsRepository.findAllByParkingLotsId(parking.getId())
      .stream()
      .collect(Collectors.groupingBy(GroupKey::of));
  }

  private void createNewGroups(List<CreatedSlots> incoming, Map<GroupKey, List<Slots>> existingByGroup,
    ParkingLots parking, Tenants tenant) {
    List<CreatedSlots> toCreate = incoming.stream()
      .filter(s -> !existingByGroup.containsKey(GroupKey.of(s)))
      .toList();

    if (toCreate.isEmpty())
      return;

    this.batchPersistSlotsUseCase.execute(SlotMapper.toEntities(toCreate, tenant, parking));
  }

  private void expandGroups(List<CreatedSlots> incoming, Map<GroupKey, List<Slots>> existingByGroup,
    ParkingLots parking, Tenants tenant) {
    List<CreatedSlots> toExpand = incoming.stream()
      .filter(s -> this.groupNeedsExpansion(s, existingByGroup))
      .map(s -> this.buildExpansionEntry(s, existingByGroup))
      .toList();

    if (toExpand.isEmpty())
      return;

    this.batchPersistSlotsUseCase.execute(SlotMapper.toEntities(toExpand, tenant, parking));
  }

  private boolean groupNeedsExpansion(CreatedSlots s, Map<GroupKey, List<Slots>> existingByGroup) {
    List<Slots> group = existingByGroup.get(GroupKey.of(s));
    return group != null && s.numberSlots() > group.size();
  }

  private CreatedSlots buildExpansionEntry(CreatedSlots s, Map<GroupKey, List<Slots>> existingByGroup) {
    int current = existingByGroup.get(GroupKey.of(s)).size();
    return new CreatedSlots(s.prefix(), s.zone(), s.slotType(), s.numberSlots() - current, current);
  }

  private void shrinkGroups(List<CreatedSlots> incoming, Map<GroupKey, List<Slots>> existingByGroup, Tenants tenant) {
    incoming.stream()
      .filter(s -> this.groupNeedsShrink(s, existingByGroup))
      .forEach(s -> this.deleteExcessSlots(s, existingByGroup, tenant));
  }

  private boolean groupNeedsShrink(CreatedSlots s, Map<GroupKey, List<Slots>> existingByGroup) {
    List<Slots> group = existingByGroup.get(GroupKey.of(s));
    return group != null && s.numberSlots() < group.size();
  }

  private void deleteExcessSlots(CreatedSlots s, Map<GroupKey, List<Slots>> existingByGroup, Tenants tenant) {
    List<Slots> group = existingByGroup.get(GroupKey.of(s));
    int excess = group.size() - s.numberSlots();
    List<UUID> excessIds = group.stream()
      .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
      .limit(excess)
      .map(Slots::getId)
      .toList();

    if (!excessIds.isEmpty()) {
      this.slotsRepository.batchDelete(excessIds, tenant.getId());
    }
  }

  private record GroupKey(SlotType type, String prefix, String zone) {

    static GroupKey of(Slots s) {
      return new GroupKey(s.getType(), s.getPrefix(), s.getZone());
    }

    static GroupKey of(CreatedSlots s) {
      return new GroupKey(s.slotType(), s.prefix(), s.zone());
    }

    @Override
    public boolean equals(Object o) {
      if (!(o instanceof GroupKey g))
        return false;
      return this.type == g.type && Objects.equals(this.prefix, g.prefix) && Objects.equals(this.zone, g.zone);
    }

    @Override
    public int hashCode() {
      return Objects.hash(this.type, this.prefix, this.zone);
    }
  }
}
