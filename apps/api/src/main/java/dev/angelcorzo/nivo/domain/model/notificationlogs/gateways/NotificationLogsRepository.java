package dev.angelcorzo.nivo.domain.model.notificationlogs.gateways;

import dev.angelcorzo.nivo.domain.model.notificationlogs.NotificationLogs;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public interface NotificationLogsRepository {
  List<NotificationLogs> findAllByUserId(UUID userId);

  List<NotificationLogs> findAllByTenantId(UUID tenantId);

  NotificationLogs save(NotificationLogs notificationLogs);

  /**
   * Anonymizes recipient contact details and clears message/error payloads for logs created before {@code cutoff}.
   *
   * @param cutoff
   *          exclusive upper bound for {@code created_at}
   * @param anonymizedAt
   *          timestamp recorded on newly anonymized rows
   * @return number of rows anonymized
   */
  int anonymizeOlderThan(OffsetDateTime cutoff, OffsetDateTime anonymizedAt);
}
