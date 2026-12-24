package dev.angelcorzo.nivo.infrastructure.entrypoint.rest.privacy.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Request payload containing the verification token sent to the requester email")
public record VerifyDataDeletionRequestDTO(
  @Schema(description = "Raw identity verification token", example = "dGVzdC10b2tlbi12YWx1ZQ") @NotBlank(message = "Verification token is required") String token) {
}
