package dev.angelcorzo.nivo.infrastructure.adapter.storage;

import dev.angelcorzo.nivo.domain.model.parkingtickets.gateways.VehiclePhotoStorageGateway;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Default no-op implementation of {@link VehiclePhotoStorageGateway} until object storage (e.g. S3/MinIO) is wired.
 */
@Slf4j
@Component
public class NoOpVehiclePhotoStorageAdapter implements VehiclePhotoStorageGateway {

  @Override
  public void deleteByUrl(final String photoUrl) {
    log.debug("No-op vehicle photo storage adapter invoked; physical deletion is not configured");
  }
}
