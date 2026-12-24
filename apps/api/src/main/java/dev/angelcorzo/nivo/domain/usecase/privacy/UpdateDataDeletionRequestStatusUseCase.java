package dev.angelcorzo.nivo.domain.usecase.privacy;

import dev.angelcorzo.nivo.domain.model.authentication.gateway.AuthenticationContextGateway;
import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequest;
import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequestStatus;
import dev.angelcorzo.nivo.domain.model.privacy.exceptions.DataDeletionRequestNotFoundException;
import dev.angelcorzo.nivo.domain.model.privacy.exceptions.InvalidDeletionStatusTransitionException;
import dev.angelcorzo.nivo.domain.model.privacy.gateway.DataDeletionRequestRepository;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/**
 * Transitions a verified ARCO data deletion request to {@code IN_REVIEW}, {@code COMPLETED}, or {@code REJECTED} and
 * records resolver audit metadata.
 */
@RequiredArgsConstructor
public class UpdateDataDeletionRequestStatusUseCase {
  private final DataDeletionRequestRepository repository;
  private final AuthenticationContextGateway authenticationContextGateway;

  public DataDeletionRequest execute(final UUID requestId,
    final DataDeletionRequestStatus targetStatus,
    final String resolutionNote) {
    final DataDeletionRequest existing = this.repository.findById(requestId)
      .orElseThrow(() -> new DataDeletionRequestNotFoundException("Data deletion request not found"));

    if (!existing.getStatus().canTransitionTo(targetStatus)) {
      throw new InvalidDeletionStatusTransitionException(
        "Cannot transition data deletion request from " + existing.getStatus() + " to " + targetStatus);
    }

    final OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
    final String normalizedNote = normalizeNote(resolutionNote);

    final DataDeletionRequest.DataDeletionRequestBuilder builder = existing.toBuilder()
      .status(targetStatus)
      .updatedAt(now);

    if (normalizedNote != null) {
      builder.resolutionNote(normalizedNote);
    }

    if (targetStatus.isTerminalResolution()) {
      builder.resolvedAt(now);
      builder.resolvedBy(this.authenticationContextGateway.getCurrentUserId());
    }

    return this.repository.save(builder.build());
  }

  private String normalizeNote(final String note) {
    if (note == null || note.isBlank()) {
      return null;
    }
    return note.trim();
  }
}
