package dev.angelcorzo.nivo.infrastructure.entrypoint.rest.privacy.dto;

import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequest;
import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequestStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;

@Schema(description = "Public confirmation returned after submitting a data deletion request")
public record SubmitDataDeletionResponseDTO(
  @Schema(description = "Unique ARCO tracking code for checking request status", example = "ARCO-1A2B3C4D") String trackingCode,

  @Schema(description = "Initial lifecycle status of the request", example = "PENDING_VERIFICATION") DataDeletionRequestStatus status,

  @Schema(description = "Timestamp when the request was recorded", example = "2026-12-24T18:30:00Z") OffsetDateTime createdAt) {

  public static SubmitDataDeletionResponseDTO fromDomain(final DataDeletionRequest request) {
    return new SubmitDataDeletionResponseDTO(request.getTrackingCode(), request.getStatus(), request.getCreatedAt());
  }
}
