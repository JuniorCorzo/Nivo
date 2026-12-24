package dev.angelcorzo.nivo.infrastructure.entrypoint.rest.privacy.dto;

import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequestStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Payload for administrators to advance or resolve a data deletion request")
public record UpdateDataDeletionStatusDTO(
  @Schema(description = "Target lifecycle status", example = "COMPLETED") @NotNull(message = "Target status is required") DataDeletionRequestStatus status,

  @Schema(description = "Optional resolution note explaining the action taken", example = "Datos personales anonimizados.") @Size(max = 2000, message = "Resolution note must not exceed 2000 characters") String resolutionNote) {
}
