package dev.angelcorzo.nivo.domain.model.privacy;

import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Domain entity representing a user data deletion or anonymization (ARCO) request.
 */
@Getter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class DataDeletionRequest {
  private UUID id;
  private String trackingCode;
  private String requesterEmail;
  private String fullName;
  private String licensePlate;
  private String reason;
  private DataDeletionRequestStatus status;
  private String verificationTokenHash;
  private OffsetDateTime verificationExpiresAt;
  private OffsetDateTime verifiedAt;
  private OffsetDateTime resolvedAt;
  private UUID resolvedBy;
  private String resolutionNote;
  private OffsetDateTime createdAt;
  private OffsetDateTime updatedAt;
}
