package dev.angelcorzo.nivo.infrastructure.entrypoint.rest.reports;

import dev.angelcorzo.nivo.domain.usecase.dashboard.dtos.OperationalReportDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST entrypoint for operational reports and CSV exports.
 *
 * <p>
 * Restricted to {@code MANAGER}, {@code OWNER} (including {@code SUPERADMIN} via role hierarchy), and explicit
 * {@code AUDITOR} authorities. {@code OPERATOR} and {@code DRIVER} roles are excluded even though the global role
 * hierarchy implies {@code AUDITOR} from {@code DRIVER}.
 */
@RestController
@RequestMapping("/reports")
@PreAuthorize("hasAnyRole('MANAGER', 'OWNER') or authentication.authorities.?[authority == 'ROLE_AUDITOR'].size() > 0")
@Tag(name = "Reports", description = "Operational and financial reports with streaming export")
@RequiredArgsConstructor
public class ReportsController {

  private final OperationalReportsService operationalReportsService;

  /**
   * Returns a paginated operational report.
   *
   * @param parkingId
   *          optional parking facility filter
   * @param pageable
   *          pagination configuration
   * @return paginated operational report
   */
  @GetMapping("/operational")
  @Operation(summary = "Get operational report paginated", description = "Paginated tickets report across single or all parking facilities")
  @ApiResponses({@ApiResponse(responseCode = "200", description = "Operational report retrieved successfully"),
    @ApiResponse(responseCode = "401", description = "Unauthorized"),
    @ApiResponse(responseCode = "403", description = "Forbidden - Manager, Owner, or Auditor role required")})
  public ResponseEntity<Page<OperationalReportDTO>> getOperationalReport(
    @Parameter(description = "Optional parking lot ID; omit to include all tenant facilities") @RequestParam(required = false) final UUID parkingId,
    @PageableDefault(size = 20) final Pageable pageable) {
    return ResponseEntity.ok(this.operationalReportsService.getOperationalReport(parkingId, pageable));
  }

  /**
   * Streams the operational report as a CSV file download.
   *
   * @param parkingId
   *          optional parking facility filter
   * @param response
   *          HTTP response to stream CSV content into
   * @throws IOException
   *           if writing to the response fails
   */
  @GetMapping("/operational/csv")
  @Operation(summary = "Export operational report to CSV", description = "Continuous streaming CSV download with zero buffer accumulation")
  @ApiResponses({@ApiResponse(responseCode = "200", description = "CSV stream started successfully"),
    @ApiResponse(responseCode = "401", description = "Unauthorized"),
    @ApiResponse(responseCode = "403", description = "Forbidden - Manager, Owner, or Auditor role required")})
  public void exportOperationalReportCsv(
    @Parameter(description = "Optional parking lot ID; omit to export all tenant facilities") @RequestParam(required = false) final UUID parkingId,
    final HttpServletResponse response)
    throws IOException {
    this.operationalReportsService.exportOperationalReportCsv(parkingId, response);
  }
}
