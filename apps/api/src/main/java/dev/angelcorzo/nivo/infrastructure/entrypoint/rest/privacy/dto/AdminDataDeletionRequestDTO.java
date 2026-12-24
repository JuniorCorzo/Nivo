package dev.angelcorzo.nivo.infrastructure.entrypoint.rest.privacy.dto;

import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequest;
import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequestStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.UUID;

@Schema(description = "Administrative view of an ARCO data deletion request (excludes verification token hashes)")
public record AdminDataDeletionRequestDTO(
  @Schema(description = "Unique identifier of the deletion request", example = "550e8400-e29b-41d4-a716-446655440000") UUID id,

  @Schema(description = "Unique ARCO tracking code", example = "ARCO-1A2B3C4D") String trackingCode,

  @Schema(description = "Normalized email address of the requester", example = "usuario@ejemplo.com") String requesterEmail,

  @Schema(description = "Optional full name provided by the requester", example = "Ana Pérez") String fullName,

  @Schema(description = "Optional license plate provided by the requester", example = "ABC123") String licensePlate,

  @Schema(description = "Optional reason or scope of the request", example = "Solicito eliminación de mis datos.") String reason,

  @Schema(description = "Current lifecycle status", example = "VERIFIED") DataDeletionRequestStatus status,

  @Schema(description = "Timestamp when requester identity was verified", example = "2026-12-24T18:45:00Z") OffsetDateTime verifiedAt,

  @Schema(description = "Timestamp when the request was resolved", example = "2026-12-26T10:00:00Z") OffsetDateTime resolvedAt,

  @Schema(description = "UUID of the administrator who resolved the request", example = "550e8400-e29b-41d4-a716-446655440001") UUID resolvedBy,

  @Schema(description = "Administrative note documenting deletion or rejection outcome", example = "Datos anonimizados en base de datos.") String resolutionNote,

  @Schema(description = "Timestamp when the request was created", example = "2026-12-24T18:30:00Z") OffsetDateTime createdAt,

  @Schema(description = "Timestamp of the most recent update", example = "2026-12-24T18:45:00Z") OffsetDateTime updatedAt) {

  public static AdminDataDeletionRequestDTO fromDomain(final DataDeletionRequest request) {
    return new AdminDataDeletionRequestDTO(request.getId(), request.getTrackingCode(), request.getRequesterEmail(),
      request.getFullName(), request.getLicensePlate(), request.getReason(), request.getStatus(),
      request.getVerifiedAt(), request.getResolvedAt(), request.getResolvedBy(), request.getResolutionNote(),
      request.getCreatedAt(), request.getUpdatedAt());
  }
}
