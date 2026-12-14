package dev.angelcorzo.nivo.domain.usecase.slot;

import dev.angelcorzo.nivo.domain.model.slots.Slots;
import dev.angelcorzo.nivo.domain.model.slots.gateways.SlotsRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/**
 * Lists all parking slots belonging to a given parking lot.
 */
@RequiredArgsConstructor
public class ListSlotsUseCase {
  private final SlotsRepository slotsRepository;

  /**
   * Retrieves every slot configured in {@code parkingLotId}.
   *
   * @param parkingLotId
   *          parking lot identifier
   * @return list of parking slots
   */
  public List<Slots> execute(UUID parkingLotId) {
    return this.slotsRepository.findAllByParkingLotsId(parkingLotId);
  }
}
