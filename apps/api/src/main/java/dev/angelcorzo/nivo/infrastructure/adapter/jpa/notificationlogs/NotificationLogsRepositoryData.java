package dev.angelcorzo.nivo.infrastructure.adapter.jpa.notificationlogs;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationLogsRepositoryData extends JpaRepository<NotificationLogsData, UUID> {

  @Query("SELECT n FROM NotificationLogsData n WHERE n.actorUser.id = ?1 OR n.recipientUser.id = ?1")
  List<NotificationLogsData> findByUserId(UUID userId);

  List<NotificationLogsData> findByTenant_Id(UUID tenantId);

  /**
   * Anonymizes contact details and clears message/error payloads for notification logs created before {@code cutoff}.
   *
   * @param cutoff
   *          exclusive upper bound for {@code created_at}
   * @param anonymizedAt
   *          timestamp recorded on newly anonymized rows
   * @return number of rows anonymized
   */
  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query(value = """
    UPDATE notification_logs
    SET recipient = '[ANONYMIZED]',
        subject = NULL,
        body = NULL,
        error_message = NULL,
        anonymized_at = :anonymizedAt
    WHERE anonymized_at IS NULL
      AND created_at < :cutoff
    """, nativeQuery = true)
  int anonymizeOlderThan(@Param("cutoff") OffsetDateTime cutoff, @Param("anonymizedAt") OffsetDateTime anonymizedAt);
}
