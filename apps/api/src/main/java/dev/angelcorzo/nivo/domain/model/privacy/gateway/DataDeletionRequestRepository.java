package dev.angelcorzo.nivo.domain.model.privacy.gateway;

import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequest;
import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequestStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Domain persistence gateway for {@link DataDeletionRequest} records.
 */
public interface DataDeletionRequestRepository {
  DataDeletionRequest save(DataDeletionRequest request);

  Optional<DataDeletionRequest> findById(UUID id);

  Optional<DataDeletionRequest> findByTrackingCodeAndEmailIgnoreCase(String trackingCode, String email);

  Optional<DataDeletionRequest> findByVerificationTokenHash(String tokenHash);

  List<DataDeletionRequest> findAll();

  List<DataDeletionRequest> findByStatus(DataDeletionRequestStatus status);

  boolean existsByTrackingCode(String trackingCode);
}
