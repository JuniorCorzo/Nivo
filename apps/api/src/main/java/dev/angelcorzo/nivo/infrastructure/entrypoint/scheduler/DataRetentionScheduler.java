package dev.angelcorzo.nivo.infrastructure.entrypoint.scheduler;

import dev.angelcorzo.nivo.domain.usecase.retention.CleanupRetentionDataUseCase;
import dev.angelcorzo.nivo.infrastructure.adapter.retention.config.RetentionProperties;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduled entry point executing automated data retention cleanup for user invitations and notification logs.
 *
 * <p>
 * Logs aggregate counts only and never records personal contact data.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataRetentionScheduler {

  private final CleanupRetentionDataUseCase cleanupRetentionDataUseCase;
  private final RetentionProperties retentionProperties;

  /**
   * Purges expired and revoked user invitations past the configured grace period.
   */
  @Scheduled(cron = "${nivo.retention.invitations.cron:0 0 3 * * *}", zone = "UTC")
  public void cleanupExpiredInvitations() {
    final RetentionProperties.InvitationsRetention config = this.retentionProperties.getInvitations();
    if (!this.retentionProperties.isEnabled() || !config.isEnabled()) {
      return;
    }

    final int graceDays = config.getGraceDays();
    final int purgedCount = this.cleanupRetentionDataUseCase.purgeExpiredInvitations(
      OffsetDateTime.now(ZoneOffset.UTC), graceDays);
    log.info("Data retention purged {} expired/revoked user invitations (graceDays={})", purgedCount, graceDays);
  }

  /**
   * Anonymizes notification log contact details and payloads past the configured retention period.
   */
  @Scheduled(cron = "${nivo.retention.notification-logs.cron:0 30 3 * * *}", zone = "UTC")
  public void anonymizeNotificationLogs() {
    final RetentionProperties.NotificationLogsRetention config = this.retentionProperties.getNotificationLogs();
    if (!this.retentionProperties.isEnabled() || !config.isEnabled()) {
      return;
    }

    final int retentionDays = config.getRetentionDays();
    final int anonymizedCount = this.cleanupRetentionDataUseCase.anonymizeNotificationLogs(
      OffsetDateTime.now(ZoneOffset.UTC), retentionDays);
    log.info("Data retention anonymized {} notification logs (retentionDays={})", anonymizedCount, retentionDays);
  }
}
