package dev.angelcorzo.nivo.domain.usecase.slot;

import dev.angelcorzo.nivo.domain.model.authentication.gateway.AuthenticationContextGateway;
import dev.angelcorzo.nivo.domain.model.slots.Slots;
import dev.angelcorzo.nivo.domain.model.slots.enums.SlotStatus;
import dev.angelcorzo.nivo.domain.model.slots.excetions.SlotCannotBeModifiedException;
import dev.angelcorzo.nivo.domain.model.slots.excetions.SlotNotFoundException;
import dev.angelcorzo.nivo.domain.model.slots.gateways.SlotsRepository;
import dev.angelcorzo.nivo.domain.model.tenants.Tenants;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.Builder;
import lombok.RequiredArgsConstructor;

/**
 * Batch-updates equipment and operational flags ({@code hasCharger}, {@code isAccessible}, {@code isActive}) on
 * selected slots belonging to the authenticated tenant, rejecting the batch if any requested slot is missing or not
 * {@code AVAILABLE}.
 */
@RequiredArgsConstructor
public class UpdateSlotMetadataUseCase {
  private final SlotsRepository slotsRepository;
  private final AuthenticationContextGateway authenticationContext;
  private final BatchPersistSlotsUseCase batchPersistSlotsUseCase;

  /**
   * Applies non-null metadata flags to all requested tenant-owned slots.
   *
   * @param command
   *          target slot IDs and optional metadata overrides
   * @return persisted updated slots
   * @throws SlotNotFoundException
   *           if any requested slot ID is not found within the authenticated tenant
   * @throws SlotCannotBeModifiedException
   *           if any targeted slot is not {@code AVAILABLE}
   */
  public List<Slots> execute(UpdateSlotMetadataCommand command) {
    final Tenants tenant = this.authenticationContext.getCurrentTenant();
    final List<Slots> slots = this.slotsRepository.findAllByIdInAndTenantId(command.slotIds(), tenant.getId());

    if (slots.size() != command.slotIds().size()) {
      final Set<UUID> foundIds = slots.stream().map(Slots::getId).collect(Collectors.toSet());

      for (UUID requestedId : command.slotIds()) {
        if (!foundIds.contains(requestedId)) {
          throw new SlotNotFoundException(requestedId);
        }
      }
    }

    final List<UUID> conflictingIds = slots.stream()
      .filter(s -> s.getStatus() != SlotStatus.AVAILABLE)
      .map(Slots::getId)
      .toList();

    if (!conflictingIds.isEmpty()) {
      throw new SlotCannotBeModifiedException(conflictingIds);
    }

    final List<Slots> updatedSlots = slots.stream().map(s -> {
      Slots.SlotsBuilder builder = s.toBuilder();
      if (command.hasCharger() != null)
        builder.hasCharger(command.hasCharger());
      if (command.isAccessible() != null)
        builder.isAccessible(command.isAccessible());
      if (command.isActive() != null)
        builder.isActive(command.isActive());
      return builder.build();
    }).toList();

    return this.batchPersistSlotsUseCase.execute(updatedSlots);
  }

  @Builder(toBuilder = true)
  public record UpdateSlotMetadataCommand(List<UUID> slotIds, Boolean hasCharger, Boolean isAccessible,
    Boolean isActive) {
  }
}
