package dev.angelcorzo.nivo.infrastructure.entrypoint.rest.dashboard.sse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Server-Sent Events (SSE) entrypoint pushing real-time dashboard refresh signals scoped to a single parking lot or the
 * entire authenticated tenant.
 */
@RestController
@RequestMapping("/dashboard")
@Tag(name = "Dashboard Stream", description = "Server-Sent Events reactive metrics streaming")
@RequiredArgsConstructor
public class DashboardStreamController {

  private final DashboardSseRegistry sseRegistry;

  @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  @Operation(summary = "Subscribe to SSE dashboard updates", description = "Dual-scope SSE streaming: single facility if parkingId provided, else consolidated global tenant stream")
  @ApiResponses({@ApiResponse(responseCode = "200", description = "SSE stream established"),
    @ApiResponse(responseCode = "401", description = "Unauthorized")})
  public SseEmitter subscribe(
    @Parameter(description = "Optional parking lot ID; omit for tenant-wide stream") @RequestParam(required = false) final UUID parkingId) {
    return sseRegistry.createEmitter(parkingId);
  }
}
