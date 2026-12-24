package dev.angelcorzo.nivo.infrastructure.adapter.jpa.privacy;

import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequestStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * JPA entity mapped to {@code nivo.data_deletion_requests}.
 */
@Entity
@Table(name = "data_deletion_requests", schema = "nivo")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DataDeletionRequestData {
  @Id
  private UUID id;

  @Column(name = "tracking_code", nullable = false, unique = true, length = 32)
  private String trackingCode;

  @Column(name = "requester_email", nullable = false, length = 255)
  private String requesterEmail;

  @Column(name = "full_name", length = 150)
  private String fullName;

  @Column(name = "license_plate", length = 20)
  private String licensePlate;

  @Column(name = "reason", columnDefinition = "TEXT")
  private String reason;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 24)
  private DataDeletionRequestStatus status;

  @Column(name = "verification_token_hash", length = 64)
  private String verificationTokenHash;

  @Column(name = "verification_expires_at", columnDefinition = "TIMESTAMPTZ")
  private OffsetDateTime verificationExpiresAt;

  @Column(name = "verified_at", columnDefinition = "TIMESTAMPTZ")
  private OffsetDateTime verifiedAt;

  @Column(name = "resolved_at", columnDefinition = "TIMESTAMPTZ")
  private OffsetDateTime resolvedAt;

  @Column(name = "resolved_by")
  private UUID resolvedBy;

  @Column(name = "resolution_note", columnDefinition = "TEXT")
  private String resolutionNote;

  @Column(name = "created_at", nullable = false, columnDefinition = "TIMESTAMPTZ")
  private OffsetDateTime createdAt;

  @Column(name = "updated_at", nullable = false, columnDefinition = "TIMESTAMPTZ")
  private OffsetDateTime updatedAt;
}
