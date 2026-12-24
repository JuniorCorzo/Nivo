package dev.angelcorzo.nivo.domain.usecase.privacy;

import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequest;
import dev.angelcorzo.nivo.domain.model.privacy.exceptions.DataDeletionRequestNotFoundException;
import dev.angelcorzo.nivo.domain.model.privacy.gateway.DataDeletionRequestRepository;
import java.util.Locale;
import lombok.RequiredArgsConstructor;

/**
 * Looks up a data deletion request by both tracking code and requester email (case-insensitive) to prevent enumeration.
 */
@RequiredArgsConstructor
public class GetDataDeletionRequestStatusUseCase {
  private final DataDeletionRequestRepository repository;

  public DataDeletionRequest execute(final String trackingCode, final String email) {
    if (trackingCode == null || trackingCode.isBlank() || email == null || email.isBlank()) {
      throw new DataDeletionRequestNotFoundException("Data deletion request not found");
    }

    final String normalizedCode = trackingCode.trim().toUpperCase(Locale.ROOT);
    final String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

    return this.repository.findByTrackingCodeAndEmailIgnoreCase(normalizedCode, normalizedEmail)
      .orElseThrow(() -> new DataDeletionRequestNotFoundException("Data deletion request not found"));
  }
}
