package dev.angelcorzo.nivo.domain.model.parkingtickets.gateways;

/**
 * Storage port for deleting vehicle photographs referenced by parking tickets.
 *
 * <p>
 * Implementations should delete the underlying binary object when physical object storage (e.g. S3/MinIO) is
 * configured, without logging sensitive URLs or personally identifiable information.
 */
public interface VehiclePhotoStorageGateway {
  /**
   * Deletes the stored vehicle photograph identified by the given URL.
   *
   * @param photoUrl
   *          reference URL of the vehicle photo to delete
   */
  void deleteByUrl(String photoUrl);
}
