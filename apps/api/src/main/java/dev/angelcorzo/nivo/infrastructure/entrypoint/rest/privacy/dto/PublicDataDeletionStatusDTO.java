package dev.angelcorzo.nivo.infrastructure.entrypoint.rest.privacy.dto;

import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequest;
import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequestStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;

@Schema(description = "Sanitized public status snapshot of an ARCO data deletion request")
public record PublicDataDeletionStatusDTO(
  @Schema(description = "Unique ARCO tracking code", example = "ARCO-1A2B3C4D") String trackingCode,

  @Schema(description = "Current lifecycle status", example = "VERIFIED") DataDeletionRequestStatus status,

  @Schema(description = "Timestamp when the request was submitted", example = "2026-12-24T18:30:00Z") OffsetDateTime createdAt,

  @Schema(description = "Timestamp when requester identity was verified", example = "2026-12-24T18:45:00Z") OffsetDateTime verifiedAt,

  @Schema(description = "Timestamp when the request was completed or rejected", example = "2026-12-26T10:00:00Z") OffsetDateTime resolvedAt,

  @Schema(description = "Timestamp of the most recent status update", example = "2026-12-24T18:45:00Z") OffsetDateTime updatedAt) {

  public static PublicDataDeletionStatusDTO fromDomain(final DataDeletionRequest request) {
    return new PublicDataDeletionStatusDTO(request.getTrackingCode(), request.getStatus(), request.getCreatedAt(),
      request.getVerifiedAt(), request.getResolvedAt(), request.getUpdatedAt());
  }
}
