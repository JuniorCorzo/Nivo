package dev.angelcorzo.nivo.domain.usecase.parkinglot;

import dev.angelcorzo.nivo.domain.model.authentication.gateway.AuthenticationContextGateway;
import dev.angelcorzo.nivo.domain.model.parkinglots.ParkingLots;
import dev.angelcorzo.nivo.domain.model.parkinglots.ParkingTelemetry;
import dev.angelcorzo.nivo.domain.model.parkinglots.exceptions.ParkingNotExistsException;
import dev.angelcorzo.nivo.domain.model.parkinglots.gateways.ParkingLotsRepository;
import dev.angelcorzo.nivo.domain.model.parkinglots.gateways.ParkingTelemetryGateway;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/**
 * Retrieves real-time operational telemetry for a parking lot after validating that it belongs to the authenticated
 * tenant.
 */
@RequiredArgsConstructor
public class GetParkingTelemetryUseCase {
  private final ParkingLotsRepository parkingLotsRepository;
  private final AuthenticationContextGateway authenticationContext;
  private final ParkingTelemetryGateway parkingTelemetryGateway;

  /**
   * Returns current telemetry (occupancy, vehicle mix, arrears, shift revenue) for a tenant-owned parking lot.
   *
   * @param parkingId
   *          parking lot identifier
   * @return real-time operational telemetry snapshot
   * @throws ParkingNotExistsException
   *           if the parking lot does not exist or belongs to another tenant
   */
  public ParkingTelemetry execute(final UUID parkingId) {
    final UUID tenantId = this.authenticationContext.getCurrentTenantId();
    final ParkingLots parkingLot = this.parkingLotsRepository.findById(parkingId)
      .orElseThrow(() -> new ParkingNotExistsException(parkingId));

    if (parkingLot.getTenant() == null || !tenantId.equals(parkingLot.getTenant().id())) {
      throw new ParkingNotExistsException(parkingId);
    }

    return this.parkingTelemetryGateway.getTelemetry(parkingId);
  }
}
