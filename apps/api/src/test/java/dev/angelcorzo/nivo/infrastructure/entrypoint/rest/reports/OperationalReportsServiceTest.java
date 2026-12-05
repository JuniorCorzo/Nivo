package dev.angelcorzo.nivo.infrastructure.entrypoint.rest.reports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import dev.angelcorzo.nivo.domain.usecase.dashboard.GetOperationalReportUseCase;
import dev.angelcorzo.nivo.domain.usecase.dashboard.dtos.OperationalReportDTO;
import dev.angelcorzo.nivo.infrastructure.adapter.metrics.BackendOperationsMetricsManager;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

@DisplayName("OperationalReportsService CSV Export Tests")
class OperationalReportsServiceTest {

  @Test
  @DisplayName("Should neutralize spreadsheet formula payloads in exported CSV cells")
  void shouldNeutralizeSpreadsheetFormulasInCsvExport() throws Exception {
    final GetOperationalReportUseCase reportUseCase = mock(GetOperationalReportUseCase.class);
    final BackendOperationsMetricsManager metricsManager = mock(BackendOperationsMetricsManager.class);
    final OperationalReportsService service = new OperationalReportsService(reportUseCase, metricsManager);

    final UUID parkingId = UUID.randomUUID();
    final UUID ticketId = UUID.randomUUID();
    final OperationalReportDTO formulaRow = OperationalReportDTO.builder()
      .ticketId(ticketId)
      .licensePlate("+cmd|' /C calc'!A0")
      .slotNumber("A1")
      .slotType("CAR")
      .entryTime(OffsetDateTime.parse("2026-01-01T10:00:00Z"))
      .exitTime(OffsetDateTime.parse("2026-01-01T11:00:00Z"))
      .durationMinutes(60.0)
      .ticketStatus("PAID")
      .totalToCharge(BigDecimal.TEN)
      .paymentMethod("CASH")
      .parkingName("=1+1")
      .build();
    final OperationalReportDTO extraPayloadsRow = OperationalReportDTO.builder()
      .ticketId(ticketId)
      .licensePlate("-2+3")
      .slotNumber("@SUM(1+1)")
      .slotType("\t=1+1")
      .entryTime(OffsetDateTime.parse("2026-01-01T10:00:00Z"))
      .exitTime(OffsetDateTime.parse("2026-01-01T11:00:00Z"))
      .durationMinutes(30.0)
      .ticketStatus("PAID")
      .totalToCharge(BigDecimal.ONE)
      .paymentMethod("CARD")
      .parkingName("Sede, \"Norte\"\nPiso 2")
      .build();

    when(reportUseCase.executeForExport(parkingId)).thenReturn(List.of(formulaRow, extraPayloadsRow));

    final MockHttpServletResponse response = new MockHttpServletResponse();
    service.exportOperationalReportCsv(parkingId, response);

    final String csv = response.getContentAsString();
    assertThat(csv).contains("'+cmd|' /C calc'!A0");
    assertThat(csv).contains("'=1+1");
    assertThat(csv).contains("'-2+3");
    assertThat(csv).contains("'@SUM(1+1)");
    assertThat(csv).contains("'\t=1+1");
    assertThat(csv).contains("\"Sede, \"\"Norte\"\"\nPiso 2\"");
  }
}
