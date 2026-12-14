package dev.angelcorzo.nivo.domain.usecase.slot;

import dev.angelcorzo.nivo.domain.model.slots.Slots;
import dev.angelcorzo.nivo.domain.model.slots.gateways.SlotsRepository;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;

/**
 * Persists a list of {@link Slots} entities in fixed-size chunks of 50 to bound database batch memory and round-trips.
 */
@RequiredArgsConstructor
public class BatchPersistSlotsUseCase {
  private final SlotsRepository slotsRepository;

  /**
   * Saves all supplied slots in sequential batches of up to 50 items.
   *
   * @param slots
   *          slot entities to persist
   * @return persisted slot entities
   */
  public List<Slots> execute(List<Slots> slots) {
    List<Slots> pending = new ArrayList<>(slots);
    List<Slots> result = new ArrayList<>();

    while (!pending.isEmpty()) {
      List<Slots> batch = pending.subList(0, Math.min(50, pending.size()));
      result.addAll(this.slotsRepository.saveAllEntities(batch));
      batch.clear();
    }

    return result;
  }
}
