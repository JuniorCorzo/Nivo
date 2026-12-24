package dev.angelcorzo.nivo.domain.usecase.privacy;

import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequest;
import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequestStatus;
import dev.angelcorzo.nivo.domain.model.privacy.SubmitDataDeletionResult;
import dev.angelcorzo.nivo.domain.model.privacy.exceptions.InvalidDeletionRequestException;
import dev.angelcorzo.nivo.domain.model.privacy.gateway.DataDeletionRequestRepository;
import dev.angelcorzo.nivo.domain.model.privacy.util.DeletionTokenHasher;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/**
 * Creates a new ARCO data deletion request with a unique tracking code and a SHA-256 hashed verification token expiring
 * in 24 hours.
 */
@RequiredArgsConstructor
public class SubmitDataDeletionRequestUseCase {
  private static final int VERIFICATION_TTL_HOURS = 24;
  private static final int MAX_TRACKING_CODE_ATTEMPTS = 5;

  private final DataDeletionRequestRepository repository;

  public SubmitDataDeletionResult execute(final String email,
    final String fullName,
    final String licensePlate,
    final String reason) {
    final String normalizedEmail = normalizeEmail(email);
    final String trackingCode = generateUniqueTrackingCode();
    final String rawToken = DeletionTokenHasher.generateVerificationToken();
    final String tokenHash = DeletionTokenHasher.sha256Hex(rawToken);
    final OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

    final DataDeletionRequest request = DataDeletionRequest.builder()
      .id(UUID.randomUUID())
      .trackingCode(trackingCode)
      .requesterEmail(normalizedEmail)
      .fullName(normalizeOptional(fullName))
      .licensePlate(normalizeOptional(licensePlate))
      .reason(normalizeOptional(reason))
      .status(DataDeletionRequestStatus.PENDING_VERIFICATION)
      .verificationTokenHash(tokenHash)
      .verificationExpiresAt(now.plusHours(VERIFICATION_TTL_HOURS))
      .createdAt(now)
      .updatedAt(now)
      .build();

    final DataDeletionRequest saved = this.repository.save(request);
    return new SubmitDataDeletionResult(saved, rawToken);
  }

  private String normalizeEmail(final String email) {
    if (email == null || email.isBlank()) {
      throw new InvalidDeletionRequestException("Requester email is required");
    }
    return email.trim().toLowerCase(Locale.ROOT);
  }

  private String normalizeOptional(final String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return value.trim();
  }

  private String generateUniqueTrackingCode() {
    for (int attempt = 0; attempt < MAX_TRACKING_CODE_ATTEMPTS; attempt++) {
      final String candidate = DeletionTokenHasher.generateTrackingCode();
      if (!this.repository.existsByTrackingCode(candidate)) {
        return candidate;
      }
    }
    throw new IllegalStateException("Unable to generate a unique ARCO tracking code");
  }
}
