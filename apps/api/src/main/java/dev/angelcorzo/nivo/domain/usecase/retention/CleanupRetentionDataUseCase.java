package dev.angelcorzo.nivo.domain.usecase.retention;

import dev.angelcorzo.nivo.domain.model.notificationlogs.gateways.NotificationLogsRepository;
import dev.angelcorzo.nivo.domain.model.userinvitations.gateways.UserInvitationsRepository;
import java.time.OffsetDateTime;
import java.util.Objects;
import lombok.RequiredArgsConstructor;

/**
 * Use case responsible for enforcing data retention policies on expired/revoked user invitations and historical
 * notification logs.
 */
@RequiredArgsConstructor
public class CleanupRetentionDataUseCase {

  private final UserInvitationsRepository userInvitationsRepository;
  private final NotificationLogsRepository notificationLogsRepository;

  /**
   * Purges {@code EXPIRED} and {@code REVOKED} user invitations older than the given grace period.
   *
   * @param referenceTime
   *          current UTC timestamp used to compute the retention cutoff
   * @param graceDays
   *          number of days to keep expired/revoked invitations before purging; must be positive
   * @return number of purged invitation rows
   */
  public int purgeExpiredInvitations(final OffsetDateTime referenceTime, final int graceDays) {
    Objects.requireNonNull(referenceTime, "referenceTime must not be null");
    if (graceDays <= 0) {
      throw new IllegalArgumentException("graceDays must be greater than zero");
    }

    final OffsetDateTime cutoff = referenceTime.minusDays(graceDays);
    return this.userInvitationsRepository.purgeExpiredAndRevokedBefore(cutoff);
  }

  /**
   * Anonymizes contact details and clears message/error payloads from notification logs older than the given retention
   * period while preserving aggregate metadata.
   *
   * @param referenceTime
   *          current UTC timestamp used to compute the retention cutoff and anonymization timestamp
   * @param retentionDays
   *          number of days to retain notification log PII before anonymizing; must be positive
   * @return number of anonymized notification log rows
   */
  public int anonymizeNotificationLogs(final OffsetDateTime referenceTime, final int retentionDays) {
    Objects.requireNonNull(referenceTime, "referenceTime must not be null");
    if (retentionDays <= 0) {
      throw new IllegalArgumentException("retentionDays must be greater than zero");
    }

    final OffsetDateTime cutoff = referenceTime.minusDays(retentionDays);
    return this.notificationLogsRepository.anonymizeOlderThan(cutoff, referenceTime);
  }
}
