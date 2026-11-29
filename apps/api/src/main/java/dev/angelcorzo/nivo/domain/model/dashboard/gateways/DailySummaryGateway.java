package dev.angelcorzo.nivo.domain.model.dashboard.gateways;

import dev.angelcorzo.nivo.domain.model.dashboard.DailySummaryModel;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface DailySummaryGateway {
  <T> Optional<T> findDashboardSummary(UUID tenantId, UUID parkingId, LocalDate targetDate,
    int comparisonDays);

  Optional<DailySummaryModel> findByParkingLotIdAndSummaryDate(UUID parkingLotId, LocalDate summaryDate);
}
