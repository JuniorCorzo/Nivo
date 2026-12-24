package dev.angelcorzo.nivo.infrastructure.entrypoint.scheduler;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.angelcorzo.nivo.domain.usecase.retention.CleanupRetentionDataUseCase;
import dev.angelcorzo.nivo.infrastructure.adapter.retention.config.RetentionProperties;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("DataRetentionScheduler Unit Tests")
class DataRetentionSchedulerTest {

  private CleanupRetentionDataUseCase cleanupRetentionDataUseCase;
  private RetentionProperties retentionProperties;
  private DataRetentionScheduler scheduler;

  @BeforeEach
  void setUp() {
    this.cleanupRetentionDataUseCase = mock(CleanupRetentionDataUseCase.class);
    this.retentionProperties = new RetentionProperties();
    this.scheduler = new DataRetentionScheduler(this.cleanupRetentionDataUseCase, this.retentionProperties);
  }

  @Test
  @DisplayName("Should execute invitation purge when global and invitation retention are enabled")
  void shouldPurgeInvitationsWhenEnabled() {
    this.retentionProperties.setEnabled(true);
    this.retentionProperties.getInvitations().setEnabled(true);
    this.retentionProperties.getInvitations().setGraceDays(90);
    when(this.cleanupRetentionDataUseCase.purgeExpiredInvitations(any(OffsetDateTime.class), eq(90))).thenReturn(3);

    this.scheduler.cleanupExpiredInvitations();

    verify(this.cleanupRetentionDataUseCase).purgeExpiredInvitations(any(OffsetDateTime.class), eq(90));
  }

  @Test
  @DisplayName("Should skip invitation purge when global retention is disabled")
  void shouldSkipInvitationsWhenGlobalDisabled() {
    this.retentionProperties.setEnabled(false);

    this.scheduler.cleanupExpiredInvitations();

    verify(this.cleanupRetentionDataUseCase, never()).purgeExpiredInvitations(any(), eq(90));
  }

  @Test
  @DisplayName("Should skip invitation purge when invitation retention is disabled")
  void shouldSkipInvitationsWhenFeatureDisabled() {
    this.retentionProperties.setEnabled(true);
    this.retentionProperties.getInvitations().setEnabled(false);

    this.scheduler.cleanupExpiredInvitations();

    verify(this.cleanupRetentionDataUseCase, never()).purgeExpiredInvitations(any(), eq(90));
  }

  @Test
  @DisplayName("Should execute notification log anonymization when global and log retention are enabled")
  void shouldAnonymizeNotificationLogsWhenEnabled() {
    this.retentionProperties.setEnabled(true);
    this.retentionProperties.getNotificationLogs().setEnabled(true);
    this.retentionProperties.getNotificationLogs().setRetentionDays(365);
    when(this.cleanupRetentionDataUseCase.anonymizeNotificationLogs(any(OffsetDateTime.class), eq(365)))
      .thenReturn(15);

    this.scheduler.anonymizeNotificationLogs();

    verify(this.cleanupRetentionDataUseCase).anonymizeNotificationLogs(any(OffsetDateTime.class), eq(365));
  }

  @Test
  @DisplayName("Should skip notification log anonymization when global retention is disabled")
  void shouldSkipNotificationLogsWhenGlobalDisabled() {
    this.retentionProperties.setEnabled(false);

    this.scheduler.anonymizeNotificationLogs();

    verify(this.cleanupRetentionDataUseCase, never()).anonymizeNotificationLogs(any(), eq(365));
  }

  @Test
  @DisplayName("Should skip notification log anonymization when notification logs retention is disabled")
  void shouldSkipNotificationLogsWhenFeatureDisabled() {
    this.retentionProperties.setEnabled(true);
    this.retentionProperties.getNotificationLogs().setEnabled(false);

    this.scheduler.anonymizeNotificationLogs();

    verify(this.cleanupRetentionDataUseCase, never()).anonymizeNotificationLogs(any(), eq(365));
  }
}
