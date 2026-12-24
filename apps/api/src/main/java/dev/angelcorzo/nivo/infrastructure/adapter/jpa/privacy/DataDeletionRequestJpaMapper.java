package dev.angelcorzo.nivo.infrastructure.adapter.jpa.privacy;

import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequest;
import org.springframework.stereotype.Component;

/**
 * Maps between {@link DataDeletionRequest} domain models and {@link DataDeletionRequestData} JPA entities.
 */
@Component
public class DataDeletionRequestJpaMapper {
  public DataDeletionRequest toDomain(final DataDeletionRequestData entity) {
    return DataDeletionRequest.builder()
      .id(entity.getId())
      .trackingCode(entity.getTrackingCode())
      .requesterEmail(entity.getRequesterEmail())
      .fullName(entity.getFullName())
      .licensePlate(entity.getLicensePlate())
      .reason(entity.getReason())
      .status(entity.getStatus())
      .verificationTokenHash(entity.getVerificationTokenHash())
      .verificationExpiresAt(entity.getVerificationExpiresAt())
      .verifiedAt(entity.getVerifiedAt())
      .resolvedAt(entity.getResolvedAt())
      .resolvedBy(entity.getResolvedBy())
      .resolutionNote(entity.getResolutionNote())
      .createdAt(entity.getCreatedAt())
      .updatedAt(entity.getUpdatedAt())
      .build();
  }

  public DataDeletionRequestData toEntity(final DataDeletionRequest domain) {
    return DataDeletionRequestData.builder()
      .id(domain.getId())
      .trackingCode(domain.getTrackingCode())
      .requesterEmail(domain.getRequesterEmail())
      .fullName(domain.getFullName())
      .licensePlate(domain.getLicensePlate())
      .reason(domain.getReason())
      .status(domain.getStatus())
      .verificationTokenHash(domain.getVerificationTokenHash())
      .verificationExpiresAt(domain.getVerificationExpiresAt())
      .verifiedAt(domain.getVerifiedAt())
      .resolvedAt(domain.getResolvedAt())
      .resolvedBy(domain.getResolvedBy())
      .resolutionNote(domain.getResolutionNote())
      .createdAt(domain.getCreatedAt())
      .updatedAt(domain.getUpdatedAt())
      .build();
  }
}
