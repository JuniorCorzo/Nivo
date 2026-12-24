package dev.angelcorzo.nivo.infrastructure.entrypoint.rest.privacy.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Request payload to submit a new ARCO data deletion or anonymization request")
public record SubmitDataDeletionRequestDTO(
  @Schema(description = "Email address of the data subject for identity verification and tracking", example = "usuario@ejemplo.com") @NotBlank(message = "Email is required") @Email(message = "Email must be valid") @Size(max = 255, message = "Email must not exceed 255 characters") String email,

  @Schema(description = "Optional full name of the requester", example = "Ana Pérez") @Size(max = 150, message = "Full name must not exceed 150 characters") String fullName,

  @Schema(description = "Optional vehicle license plate associated with the request", example = "ABC123") @Size(max = 20, message = "License plate must not exceed 20 characters") String licensePlate,

  @Schema(description = "Optional reason or scope of the deletion request", example = "Solicito la eliminación de mis datos personales.") @Size(max = 2000, message = "Reason must not exceed 2000 characters") String reason) {
}
