package dev.angelcorzo.nivo.domain.usecase.slot;

import dev.angelcorzo.nivo.domain.model.parkinglots.ParkingLots;
import dev.angelcorzo.nivo.domain.model.parkinglots.exceptions.ParkingNotExistsException;
import dev.angelcorzo.nivo.domain.model.parkinglots.gateways.ParkingLotsRepository;
import dev.angelcorzo.nivo.domain.model.slots.Slots;
import dev.angelcorzo.nivo.domain.model.slots.enums.SlotType;
import dev.angelcorzo.nivo.domain.model.slots.gateways.SlotsRepository;
import dev.angelcorzo.nivo.domain.model.utils.StringUtils;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.Builder;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class DeleteSlotGroupUseCase {

  private final SlotsRepository slotsRepository;
  private final ParkingLotsRepository parkingLotsRepository;

  public void execute(DeleteSlotGroupCommand command) {
    final ParkingLots parkingLot = this.parkingLotsRepository.findById(command.parkingId())
      .orElseThrow(() -> new ParkingNotExistsException(command.parkingId()));

    final List<UUID> slotIds = this.slotsRepository.findAllByParkingLotsId(command.parkingId())
      .stream()
      .filter(slot -> slot.getType() == command.slotType()
        && Objects.equals(StringUtils.normalize(slot.getPrefix()), StringUtils.normalize(command.prefix()))
        && Objects.equals(StringUtils.normalize(slot.getZone()), StringUtils.normalize(command.zone())))
      .map(Slots::getId)
      .toList();

    if (!slotIds.isEmpty()) {
      this.slotsRepository.batchDelete(slotIds, parkingLot.getTenant().id());
    }
  }

  @Builder
  public record DeleteSlotGroupCommand(UUID parkingId, SlotType slotType, String prefix, String zone) {
  }
}
