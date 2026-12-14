package dev.angelcorzo.nivo.infrastructure.entrypoint.rest.dashboard;

import dev.angelcorzo.nivo.domain.usecase.dashboard.GetDashboardSummaryUseCase;
import dev.angelcorzo.nivo.domain.usecase.dashboard.GetHourlyOccupancyUseCase;
import dev.angelcorzo.nivo.domain.usecase.dashboard.GetParkingsComparisonUseCase;
import dev.angelcorzo.nivo.domain.usecase.dashboard.dtos.DashboardSummaryDTO;
import dev.angelcorzo.nivo.domain.usecase.dashboard.dtos.HourlyOccupancyDTO;
import dev.angelcorzo.nivo.domain.usecase.dashboard.dtos.ParkingComparisonDTO;
import dev.angelcorzo.nivo.infrastructure.adapter.metrics.BackendOperationsMetricsManager;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST entrypoint exposing dual-scope dashboard analytics (single parking lot or consolidated tenant view) for daily
 * KPI summaries, hourly occupancy curves, and cross-facility comparisons.
 */
@RestController
@RequestMapping("/dashboard")
@Tag(name = "Dashboard", description = "Real-time metrics, summaries and comparative analytics")
@RequiredArgsConstructor
public class DashboardController {

  private final GetDashboardSummaryUseCase summaryUseCase;
  private final GetHourlyOccupancyUseCase hourlyUseCase;
  private final GetParkingsComparisonUseCase comparisonUseCase;
  private final BackendOperationsMetricsManager metricsManager;

  @GetMapping("/summary")
  @Operation(summary = "Get dashboard summary", description = "Dual-scope summary: single parking if parkingId provided, else consolidated global tenant summary")
  @ApiResponses({@ApiResponse(responseCode = "200", description = "Dashboard summary retrieved successfully"),
    @ApiResponse(responseCode = "401", description = "Unauthorized"),
    @ApiResponse(responseCode = "404", description = "Parking lot not found")})
  public ResponseEntity<DashboardSummaryDTO> getSummary(
    @Parameter(description = "Optional parking lot ID; omit for consolidated tenant summary") @RequestParam(required = false) final UUID parkingId,
    @Parameter(description = "Optional target date (ISO-8601); defaults to today") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) final LocalDate date) {
    try {
      return ResponseEntity.ok(summaryUseCase.execute(parkingId, date));
    } finally {
      if (metricsManager != null) {
        metricsManager.recordAnalyticsQueryDuration("daily", () -> {});
      }
    }
  }

  @GetMapping("/occupancy-hourly")
  @Operation(summary = "Get hourly occupancy", description = "Time-series occupancy curve for single facility or tenant consolidated scope")
  @ApiResponses({@ApiResponse(responseCode = "200", description = "Hourly occupancy retrieved successfully"),
    @ApiResponse(responseCode = "401", description = "Unauthorized")})
  public ResponseEntity<List<HourlyOccupancyDTO>> getHourlyOccupancy(
    @Parameter(description = "Optional parking lot ID; omit for consolidated tenant scope") @RequestParam(required = false) final UUID parkingId,
    @Parameter(description = "Optional range start timestamp (ISO-8601)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) final OffsetDateTime startDate,
    @Parameter(description = "Optional range end timestamp (ISO-8601)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) final OffsetDateTime endDate) {
    try {
      return ResponseEntity.ok(hourlyUseCase.execute(parkingId, startDate, endDate));
    } finally {
      if (metricsManager != null) {
        metricsManager.recordAnalyticsQueryDuration("hourly", () -> {});
      }
    }
  }

  @GetMapping("/parkings-comparison")
  @Operation(summary = "Get parkings comparison", description = "Ranking comparison across all parking facilities of tenant")
  @ApiResponses({@ApiResponse(responseCode = "200", description = "Parkings comparison retrieved successfully"),
    @ApiResponse(responseCode = "401", description = "Unauthorized")})
  public ResponseEntity<List<ParkingComparisonDTO>> getParkingsComparison(
    @Parameter(description = "Optional range start date (ISO-8601)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) final LocalDate startDate,
    @Parameter(description = "Optional range end date (ISO-8601)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) final LocalDate endDate) {
    try {
      return ResponseEntity.ok(comparisonUseCase.execute(startDate, endDate));
    } finally {
      if (metricsManager != null) {
        metricsManager.recordAnalyticsQueryDuration("daily", () -> {});
      }
    }
  }
}
