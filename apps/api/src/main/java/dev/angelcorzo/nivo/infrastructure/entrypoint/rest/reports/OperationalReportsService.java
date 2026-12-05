package dev.angelcorzo.nivo.infrastructure.entrypoint.rest.reports;

import dev.angelcorzo.nivo.domain.model.dashboard.PageResult;
import dev.angelcorzo.nivo.domain.usecase.dashboard.GetOperationalReportUseCase;
import dev.angelcorzo.nivo.domain.usecase.dashboard.dtos.OperationalReportDTO;
import dev.angelcorzo.nivo.infrastructure.adapter.metrics.BackendOperationsMetricsManager;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

/**
 * Application service coordinating operational report pagination, CSV streaming export, and analytics metrics recording
 * for {@link ReportsController}.
 */
@Service
@RequiredArgsConstructor
public class OperationalReportsService {

  private final GetOperationalReportUseCase reportUseCase;
  private final BackendOperationsMetricsManager metricsManager;

  /**
   * Retrieves a paginated operational report for an optional parking facility.
   *
   * @param parkingId
   *          optional parking lot identifier; {@code null} aggregates across the tenant
   * @param pageable
   *          pagination parameters
   * @return Spring Data {@link Page} of operational report rows
   */
  public Page<OperationalReportDTO> getOperationalReport(final UUID parkingId, final Pageable pageable) {
    try {
      final PageResult<OperationalReportDTO> domainPage = this.reportUseCase.execute(parkingId,
        pageable.getPageNumber(), pageable.getPageSize());
      return new PageImpl<>(domainPage.getContent(), pageable, domainPage.getTotalElements());
    } finally {
      if (this.metricsManager != null) {
        this.metricsManager.recordAnalyticsQueryDuration("ops", () -> {});
      }
    }
  }

  /**
   * Streams the operational report as a UTF-8 CSV attachment directly to the HTTP response.
   *
   * @param parkingId
   *          optional parking lot identifier; {@code null} exports across the tenant
   * @param response
   *          HTTP servlet response used for streaming
   * @throws IOException
   *           if writing to the response stream fails
   */
  public void exportOperationalReportCsv(final UUID parkingId, final HttpServletResponse response) throws IOException {
    response.setContentType("text/csv;charset=UTF-8");
    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
    final String scopeName = parkingId != null ? parkingId.toString() : "global";
    final String fileName = "operational-report-" + scopeName + "-" + LocalDate.now() + ".csv";
    response.setHeader("Content-Disposition", "attachment; filename=\"" + fileName + "\"");

    try (final PrintWriter writer = response.getWriter()) {
      writer.println("Ticket ID,Placa,Plaza,Tipo,Entrada,Salida,Minutos,Estado,Total,Metodo Pago,Sede");

      final List<OperationalReportDTO> records = this.reportUseCase.executeForExport(parkingId);
      for (final OperationalReportDTO r : records) {
        writer.printf(
          "%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s%n",
          safe(r.getTicketId()),
          safe(r.getLicensePlate()),
          safe(r.getSlotNumber()),
          safe(r.getSlotType()),
          safe(r.getEntryTime()),
          safe(r.getExitTime()),
          safe(r.getDurationMinutes()),
          safe(r.getTicketStatus()),
          safe(r.getTotalToCharge()),
          safe(r.getPaymentMethod()),
          safe(r.getParkingName()));
      }
      writer.flush();
    } finally {
      if (this.metricsManager != null) {
        this.metricsManager.recordCsvExportDuration(() -> {});
      }
    }
  }

  private String safe(final Object val) {
    if (val == null) {
      return "";
    }
    String raw = val.toString();
    if (!raw.isEmpty()) {
      final char first = raw.charAt(0);
      if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r'
        || first == '\n') {
        raw = "'" + raw;
      }
    }
    final String str = raw.replace("\"", "\"\"");
    if (str.contains(",") || str.contains("\n") || str.contains("\r") || str.contains("\"")) {
      return "\"" + str + "\"";
    }
    return str;
  }
}
