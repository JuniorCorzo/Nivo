package dev.angelcorzo.nivo.domain.usecase.slot;

import dev.angelcorzo.nivo.domain.model.authentication.gateway.AuthenticationContextGateway;
import dev.angelcorzo.nivo.domain.model.commons.utils.TenantOwnershipValidator;
import dev.angelcorzo.nivo.domain.model.slots.Slots;
import dev.angelcorzo.nivo.domain.model.slots.enums.SlotStatus;
import dev.angelcorzo.nivo.domain.model.slots.enums.SlotType;
import dev.angelcorzo.nivo.domain.model.slots.excetions.SlotCannotBeModifiedException;
import dev.angelcorzo.nivo.domain.model.slots.excetions.SlotNotFoundException;
import dev.angelcorzo.nivo.domain.model.slots.gateways.SlotsRepository;
import java.util.List;
import java.util.UUID;
import lombok.Builder;
import lombok.RequiredArgsConstructor;

/**
 * Updates a single parking slot's number, type, and status while enforcing multi-tenant ownership and protecting
 * {@code OCCUPIED} slots from manual edits or manual transitions into {@code OCCUPIED}.
 */
@RequiredArgsConstructor
public class EditSlotUseCase {
  private final SlotsRepository slotsRepository;
  private final AuthenticationContextGateway authenticationContext;

  public Slots execute(UpdateSlotCommand command) {
    final UUID currentTenantId = this.authenticationContext != null
      ? this.authenticationContext.getCurrentTenantId()
      : null;
    return this.execute(command, currentTenantId);
  }

  /**
   * Validates tenant ownership and slot occupancy invariants before persisting the updated slot.
   *
   * @param command
   *          updated slot attributes
   * @param tenantId
   *          expected owning tenant identifier
   * @return updated slot entity
   * @throws SlotNotFoundException
   *           if the slot does not exist or belongs to another tenant
   * @throws SlotCannotBeModifiedException
   *           if the slot is currently {@code OCCUPIED} or the command attempts to set {@code OCCUPIED} manually
   */
  public Slots execute(UpdateSlotCommand command, UUID tenantId) {
    final Slots existing = this.slotsRepository.findById(command.id())
      .orElseThrow(() -> new SlotNotFoundException(command.id()));

    TenantOwnershipValidator.validate(tenantId, existing.getTenant(),
      () -> new SlotNotFoundException(command.id()));

    if (existing.getStatus() == SlotStatus.OCCUPIED) {
      throw new SlotCannotBeModifiedException(
        "Slot cannot be modified because it is currently OCCUPIED: " + command.id(), List.of(command.id()));
    }

    if (command.status() == SlotStatus.OCCUPIED) {
      throw new SlotCannotBeModifiedException(
        "Slot cannot be manually transitioned to OCCUPIED. Vehicle check-in is required.",
        List.of(command.id()));
    }

    final Slots updatedSlot = existing.toBuilder()
      .slotNumber(command.slotNumber())
      .type(command.type())
      .status(command.status())
      .build();

    return this.slotsRepository.save(updatedSlot);
  }

  @Builder(toBuilder = true)
  public record UpdateSlotCommand(UUID id, String slotNumber, SlotType type, SlotStatus status) {
  }
}
