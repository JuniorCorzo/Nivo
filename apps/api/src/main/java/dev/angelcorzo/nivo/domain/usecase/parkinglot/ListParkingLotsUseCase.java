package dev.angelcorzo.nivo.domain.usecase.parkinglot;

import dev.angelcorzo.nivo.domain.model.parkinglots.ParkingLotListItem;
import dev.angelcorzo.nivo.domain.model.parkinglots.gateways.ParkingLotsRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/**
 * Lists all parking lots belonging to a given tenant as lightweight summary projections.
 */
@RequiredArgsConstructor
public class ListParkingLotsUseCase {
  private final ParkingLotsRepository parkingLotsRepository;

  /**
   * Retrieves all parking lots owned by {@code tenantId}.
   *
   * @param tenantId
   *          tenant identifier enforcing multi-tenant isolation
   * @return parking lot summary list
   */
  public List<ParkingLotListItem> listParkingLots(UUID tenantId) {
    return this.parkingLotsRepository.findByTenantId(tenantId);
  }
}
