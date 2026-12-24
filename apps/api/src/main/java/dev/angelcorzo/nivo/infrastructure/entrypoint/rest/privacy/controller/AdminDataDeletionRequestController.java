package dev.angelcorzo.nivo.infrastructure.entrypoint.rest.privacy.controller;

import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequest;
import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequestStatus;
import dev.angelcorzo.nivo.domain.usecase.privacy.ListDataDeletionRequestsUseCase;
import dev.angelcorzo.nivo.domain.usecase.privacy.UpdateDataDeletionRequestStatusUseCase;
import dev.angelcorzo.nivo.infrastructure.entrypoint.rest.commons.dto.Response;
import dev.angelcorzo.nivo.infrastructure.entrypoint.rest.privacy.dto.AdminDataDeletionRequestDTO;
import dev.angelcorzo.nivo.infrastructure.entrypoint.rest.privacy.dto.UpdateDataDeletionStatusDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Authenticated administrative REST entrypoint for listing and resolving ARCO data deletion requests.
 */
@RestController
@RequestMapping("/privacy/deletion-requests")
@PreAuthorize("hasAnyRole('SUPERADMIN', 'OWNER')")
@Tag(name = "Admin Privacy", description = "Administrative management of ARCO data deletion requests")
@RequiredArgsConstructor
public class AdminDataDeletionRequestController {
  private final ListDataDeletionRequestsUseCase listUseCase;
  private final UpdateDataDeletionRequestStatusUseCase updateStatusUseCase;

  @Operation(summary = "List data deletion requests", description = "Returns all ARCO data deletion requests, optionally filtered by status")
  @ApiResponses({@ApiResponse(responseCode = "200", description = "Requests retrieved successfully")})
  @GetMapping
  public Response<List<AdminDataDeletionRequestDTO>> list(
    @Parameter(description = "Optional lifecycle status filter") @RequestParam(value = "status", required = false) final DataDeletionRequestStatus status) {
    final List<AdminDataDeletionRequestDTO> items = this.listUseCase.execute(status)
      .stream()
      .map(AdminDataDeletionRequestDTO::fromDomain)
      .toList();
    return Response.ok(items, "Data deletion requests retrieved successfully");
  }

  @Operation(summary = "Update data deletion request status", description = "Transitions a verified or in-review request to the next valid status")
  @ApiResponses({@ApiResponse(responseCode = "200", description = "Request status updated"),
    @ApiResponse(responseCode = "404", description = "Data deletion request not found"),
    @ApiResponse(responseCode = "409", description = "Invalid status transition")})
  @PatchMapping("/{id}/status")
  public Response<AdminDataDeletionRequestDTO> updateStatus(
    @Parameter(description = "Data deletion request ID", required = true) @PathVariable("id") final UUID id,
    @Valid @RequestBody final UpdateDataDeletionStatusDTO body) {
    final DataDeletionRequest updated = this.updateStatusUseCase.execute(id, body.status(), body.resolutionNote());
    return Response.ok(AdminDataDeletionRequestDTO.fromDomain(updated),
      "Data deletion request status updated successfully");
  }
}
