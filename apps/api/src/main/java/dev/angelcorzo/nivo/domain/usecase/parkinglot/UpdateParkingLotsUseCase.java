package dev.angelcorzo.nivo.domain.usecase.parkinglot;

import dev.angelcorzo.nivo.domain.model.authentication.gateway.AuthenticationContextGateway;
import dev.angelcorzo.nivo.domain.model.commons.utils.TenantOwnershipValidator;
import dev.angelcorzo.nivo.domain.model.parkinglots.ParkingLotPolicy;
import dev.angelcorzo.nivo.domain.model.parkinglots.ParkingLots;
import dev.angelcorzo.nivo.domain.model.parkinglots.dto.UpsertParkingLotsDTO;
import dev.angelcorzo.nivo.domain.model.parkinglots.exceptions.ParkingNotExistsException;
import dev.angelcorzo.nivo.domain.model.parkinglots.gateways.ParkingLotsRepository;
import dev.angelcorzo.nivo.domain.usecase.slot.BatchUpsertSlotsUseCase;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/**
 * Updates an existing tenant-owned {@link ParkingLots} aggregate and optionally batch-upserts its slot configuration.
 */
@RequiredArgsConstructor
public class UpdateParkingLotsUseCase {
  private final ParkingLotsRepository parkingLotsRepository;
  private final BatchUpsertSlotsUseCase batchUpsertSlotsUseCase;
  private final AuthenticationContextGateway authenticationContext;

  /**
   * Validates tenant ownership, persists updated parking lot attributes, and upserts any supplied slots.
   *
   * @param command
   *          updated parking lot payload
   * @return updated parking lot aggregate
   * @throws ParkingNotExistsException
   *           if the parking lot does not exist or belongs to another tenant
   */
  public ParkingLots update(final UpsertParkingLotsDTO command) {
    final ParkingLots existing = this.parkingLotsRepository.findById(command.id())
      .orElseThrow(() -> new ParkingNotExistsException(command.id()));

    // TODO(tech-debt): Migrate null-check on AuthenticationContextGateway to Result pattern.
    final UUID currentTenantId = this.authenticationContext != null
      ? this.authenticationContext.getCurrentTenantId()
      : null;

    TenantOwnershipValidator.validate(currentTenantId, existing.getTenant(),
      () -> new ParkingNotExistsException(command.id()));

    ParkingLots parking = this.buildParkingLot(command, existing);

    parking = this.parkingLotsRepository.save(parking);

    if (command.slots() != null && !command.slots().isEmpty()) {
      this.batchUpsertSlotsUseCase.execute(command.slots(), parking,
        this.authenticationContext.getCurrentTenant());
    }

    return parking;
  }

  public ParkingLots buildParkingLot(UpsertParkingLotsDTO parking) {
    final ParkingLots existing = this.parkingLotsRepository.findById(parking.id())
      .orElseThrow(() -> new ParkingNotExistsException(parking.id()));
    return this.buildParkingLot(parking, existing);
  }

  private ParkingLots buildParkingLot(UpsertParkingLotsDTO parking, ParkingLots existing) {
    return existing.toBuilder()
      .address(parking.address())
      .coordinates(parking.coordinates())
      .currency(parking.currency())
      .name(parking.name())
      .timezone(parking.timezone())
      .operatingHours(parking.operatingHours())
      .policy(parking.policy() != null ? parking.policy() : ParkingLotPolicy.defaults())
      .build();
  }
}
