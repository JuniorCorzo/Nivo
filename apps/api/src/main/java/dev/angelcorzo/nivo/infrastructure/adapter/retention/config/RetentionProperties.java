package dev.angelcorzo.nivo.infrastructure.adapter.retention.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration properties for automated data retention and PII cleanup jobs under {@code nivo.retention.*}.
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "nivo.retention")
public class RetentionProperties {

  /** Master switch for all automated retention jobs. */
  private boolean enabled = true;

  /** Retention settings for expired and revoked user invitations. */
  private InvitationsRetention invitations = new InvitationsRetention();

  /** Retention settings for historical notification logs. */
  private NotificationLogsRetention notificationLogs = new NotificationLogsRetention();

  /**
   * Configuration for {@code user_invitations} retention cleanup.
   */
  @Data
  public static class InvitationsRetention {
    /** Enables or disables expired/revoked invitation purging. */
    private boolean enabled = true;

    /** Spring cron expression (UTC) for the invitation cleanup job. */
    private String cron = "0 0 3 * * *";

    /** Grace period in days before purging expired or revoked invitations. */
    private int graceDays = 90;
  }

  /**
   * Configuration for {@code notification_logs} anonymization.
   */
  @Data
  public static class NotificationLogsRetention {
    /** Enables or disables notification log anonymization. */
    private boolean enabled = true;

    /** Spring cron expression (UTC) for the notification log anonymization job. */
    private String cron = "0 30 3 * * *";

    /** Retention period in days before anonymizing recipient contact info and message payload PII. */
    private int retentionDays = 365;
  }
}
