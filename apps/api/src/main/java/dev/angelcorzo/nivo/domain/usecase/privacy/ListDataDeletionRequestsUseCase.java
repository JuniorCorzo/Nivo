package dev.angelcorzo.nivo.domain.usecase.privacy;

import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequest;
import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequestStatus;
import dev.angelcorzo.nivo.domain.model.privacy.gateway.DataDeletionRequestRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;

/**
 * Lists ARCO data deletion requests for authorized administrators, optionally filtered by lifecycle status.
 */
@RequiredArgsConstructor
public class ListDataDeletionRequestsUseCase {
  private final DataDeletionRequestRepository repository;

  public List<DataDeletionRequest> execute(final DataDeletionRequestStatus status) {
    if (status == null) {
      return this.repository.findAll();
    }
    return this.repository.findByStatus(status);
  }
}
