package dev.angelcorzo.nivo.domain.usecase.privacy;

import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequest;
import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequestStatus;
import dev.angelcorzo.nivo.domain.model.privacy.exceptions.InvalidVerificationTokenException;
import dev.angelcorzo.nivo.domain.model.privacy.gateway.DataDeletionRequestRepository;
import dev.angelcorzo.nivo.domain.model.privacy.util.DeletionTokenHasher;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import lombok.RequiredArgsConstructor;

/**
 * Verifies requester identity by matching the SHA-256 hash of a raw verification token, checking expiry, and
 * transitioning the request from {@code PENDING_VERIFICATION} to {@code VERIFIED}.
 */
@RequiredArgsConstructor
public class VerifyDataDeletionRequestUseCase {
  private final DataDeletionRequestRepository repository;

  public DataDeletionRequest execute(final String rawToken) {
    if (rawToken == null || rawToken.isBlank()) {
      throw new InvalidVerificationTokenException("Verification token is required");
    }

    final String tokenHash = DeletionTokenHasher.sha256Hex(rawToken.trim());
    final DataDeletionRequest request = this.repository.findByVerificationTokenHash(tokenHash)
      .orElseThrow(() -> new InvalidVerificationTokenException("Invalid or expired verification token"));

    final OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
    if (request.getStatus() != DataDeletionRequestStatus.PENDING_VERIFICATION) {
      throw new InvalidVerificationTokenException("Invalid or expired verification token");
    }
    if (request.getVerificationExpiresAt() == null || request.getVerificationExpiresAt().isBefore(now)) {
      throw new InvalidVerificationTokenException("Invalid or expired verification token");
    }

    final DataDeletionRequest verified = request.toBuilder()
      .status(DataDeletionRequestStatus.VERIFIED)
      .verificationTokenHash(null)
      .verificationExpiresAt(null)
      .verifiedAt(now)
      .updatedAt(now)
      .build();

    return this.repository.save(verified);
  }
}
