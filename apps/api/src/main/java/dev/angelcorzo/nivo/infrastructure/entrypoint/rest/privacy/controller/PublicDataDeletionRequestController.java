package dev.angelcorzo.nivo.infrastructure.entrypoint.rest.privacy.controller;

import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequest;
import dev.angelcorzo.nivo.domain.model.privacy.SubmitDataDeletionResult;
import dev.angelcorzo.nivo.domain.usecase.privacy.GetDataDeletionRequestStatusUseCase;
import dev.angelcorzo.nivo.domain.usecase.privacy.SubmitDataDeletionRequestUseCase;
import dev.angelcorzo.nivo.domain.usecase.privacy.VerifyDataDeletionRequestUseCase;
import dev.angelcorzo.nivo.infrastructure.entrypoint.rest.commons.dto.Response;
import dev.angelcorzo.nivo.infrastructure.entrypoint.rest.privacy.dto.PublicDataDeletionStatusDTO;
import dev.angelcorzo.nivo.infrastructure.entrypoint.rest.privacy.dto.SubmitDataDeletionRequestDTO;
import dev.angelcorzo.nivo.infrastructure.entrypoint.rest.privacy.dto.SubmitDataDeletionResponseDTO;
import dev.angelcorzo.nivo.infrastructure.entrypoint.rest.privacy.dto.VerifyDataDeletionRequestDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Unauthenticated REST entrypoint for submitting, verifying, and tracking ARCO data deletion requests.
 */
@RestController
@RequestMapping("/public/privacy/deletion-requests")
@Tag(name = "Public Privacy", description = "Public endpoints for ARCO data deletion requests")
@RequiredArgsConstructor
public class PublicDataDeletionRequestController {
  private final SubmitDataDeletionRequestUseCase submitUseCase;
  private final VerifyDataDeletionRequestUseCase verifyUseCase;
  private final GetDataDeletionRequestStatusUseCase getStatusUseCase;

  @Operation(summary = "Submit a data deletion request", description = "Creates a new ARCO deletion request and returns its tracking code and initial status")
  @ApiResponses({@ApiResponse(responseCode = "201", description = "Data deletion request submitted"),
    @ApiResponse(responseCode = "400", description = "Invalid request payload")})
  @PostMapping
  public ResponseEntity<Response<SubmitDataDeletionResponseDTO>> submit(
    @Valid @RequestBody final SubmitDataDeletionRequestDTO body) {
    final SubmitDataDeletionResult result = this.submitUseCase.execute(
      body.email(), body.fullName(), body.licensePlate(), body.reason());
    final SubmitDataDeletionResponseDTO response = SubmitDataDeletionResponseDTO.fromDomain(result.request());
    return ResponseEntity.status(HttpStatus.CREATED)
      .body(Response.created(response, "Data deletion request submitted successfully"));
  }

  @Operation(summary = "Verify a data deletion request", description = "Validates the verification token and marks the request as VERIFIED")
  @ApiResponses({@ApiResponse(responseCode = "200", description = "Request verified successfully"),
    @ApiResponse(responseCode = "400", description = "Invalid or expired verification token")})
  @PostMapping("/verify")
  public Response<PublicDataDeletionStatusDTO> verify(@Valid @RequestBody final VerifyDataDeletionRequestDTO body) {
    final DataDeletionRequest verified = this.verifyUseCase.execute(body.token());
    return Response.ok(PublicDataDeletionStatusDTO.fromDomain(verified),
      "Data deletion request verified successfully");
  }

  @Operation(summary = "Check status of a data deletion request", description = "Retrieves sanitized status by matching both tracking code and requester email")
  @ApiResponses({@ApiResponse(responseCode = "200", description = "Request status retrieved"),
    @ApiResponse(responseCode = "404", description = "Data deletion request not found")})
  @GetMapping("/status")
  public Response<PublicDataDeletionStatusDTO> getStatus(
    @Parameter(description = "ARCO tracking code", required = true) @RequestParam("trackingCode") final String trackingCode,
    @Parameter(description = "Requester email address", required = true) @RequestParam("email") final String email) {
    final DataDeletionRequest request = this.getStatusUseCase.execute(trackingCode, email);
    return Response.ok(PublicDataDeletionStatusDTO.fromDomain(request),
      "Data deletion request status retrieved successfully");
  }
}
