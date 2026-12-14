package dev.angelcorzo.nivo.domain.usecase.slot;

import dev.angelcorzo.nivo.domain.model.slots.gateways.SlotsRepository;
import dev.angelcorzo.nivo.domain.model.slots.valueobject.SlotSummary;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/**
 * Lists aggregated {@link SlotSummary} statistics grouped by slot family for a given parking lot.
 */
@RequiredArgsConstructor
public class ListSlotsSummaryUseCase {
  private final SlotsRepository slotsRepository;

  /**
   * Returns aggregated slot summaries for {@code parkingLotId}.
   *
   * @param parkingLotId
   *          parking lot identifier
   * @return slot summary projections
   */
  public List<SlotSummary> execute(UUID parkingLotId) {
    return this.slotsRepository.findAllSummaryByParkingLotsId(parkingLotId);
  }
}
