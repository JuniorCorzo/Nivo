package dev.angelcorzo.nivo.domain.usecase.slot;

import dev.angelcorzo.nivo.domain.model.authentication.gateway.AuthenticationContextGateway;
import dev.angelcorzo.nivo.domain.model.parkinglots.gateways.ParkingLotsRepository;
import dev.angelcorzo.nivo.domain.model.slots.Slots;
import dev.angelcorzo.nivo.domain.model.slots.excetions.SlotNotFoundException;
import dev.angelcorzo.nivo.domain.model.slots.gateways.SlotsRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/**
 * Deletes a single parking slot after validating multi-tenant ownership.
 */
@RequiredArgsConstructor
public class RemoveSlotUseCase {
  private final SlotsRepository slotsRepository;
  private final ParkingLotsRepository parkingLotsRepository;
  private final AuthenticationContextGateway authenticationContext;

  public void execute(UUID id) {
    this.execute(id, this.authenticationContext.getCurrentTenantId());
  }

  /**
   * Verifies that the slot belongs to {@code tenantId} and removes it.
   *
   * @param id
   *          slot identifier
   * @param tenantId
   *          expected owning tenant identifier
   * @throws SlotNotFoundException
   *           if the slot does not exist or belongs to another tenant
   */
  public void execute(UUID id, UUID tenantId) {
    final Slots slot = this.slotsRepository.findById(id).orElseThrow(() -> new SlotNotFoundException(id));

    if (slot.getTenant() == null || !tenantId.equals(slot.getTenant().id())) {
      throw new SlotNotFoundException(id);
    }

    this.slotsRepository.batchDelete(List.of(id), tenantId);
  }
}
