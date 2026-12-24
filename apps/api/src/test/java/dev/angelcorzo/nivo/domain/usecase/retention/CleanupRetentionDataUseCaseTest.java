package dev.angelcorzo.nivo.domain.usecase.retention;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.angelcorzo.nivo.domain.model.notificationlogs.gateways.NotificationLogsRepository;
import dev.angelcorzo.nivo.domain.model.userinvitations.gateways.UserInvitationsRepository;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("CleanupRetentionDataUseCase Unit Tests")
class CleanupRetentionDataUseCaseTest {

  private UserInvitationsRepository userInvitationsRepository;
  private NotificationLogsRepository notificationLogsRepository;
  private CleanupRetentionDataUseCase useCase;

  @BeforeEach
  void setUp() {
    this.userInvitationsRepository = mock(UserInvitationsRepository.class);
    this.notificationLogsRepository = mock(NotificationLogsRepository.class);
    this.useCase = new CleanupRetentionDataUseCase(this.userInvitationsRepository, this.notificationLogsRepository);
  }

  @Test
  @DisplayName("Should purge expired and revoked invitations older than grace period")
  void shouldPurgeExpiredAndRevokedInvitationsOlderThanGracePeriod() {
    final OffsetDateTime now = OffsetDateTime.of(2026, 12, 24, 3, 0, 0, 0, ZoneOffset.UTC);
    final OffsetDateTime expectedCutoff = now.minusDays(90);
    when(this.userInvitationsRepository.purgeExpiredAndRevokedBefore(expectedCutoff)).thenReturn(7);

    final int purgedCount = this.useCase.purgeExpiredInvitations(now, 90);

    assertThat(purgedCount).isEqualTo(7);
    verify(this.userInvitationsRepository).purgeExpiredAndRevokedBefore(expectedCutoff);
  }

  @Test
  @DisplayName("Should return zero when no expired or revoked invitations match cutoff")
  void shouldReturnZeroWhenNoInvitationsToPurge() {
    final OffsetDateTime now = OffsetDateTime.of(2026, 12, 24, 3, 0, 0, 0, ZoneOffset.UTC);
    final OffsetDateTime expectedCutoff = now.minusDays(90);
    when(this.userInvitationsRepository.purgeExpiredAndRevokedBefore(expectedCutoff)).thenReturn(0);

    final int purgedCount = this.useCase.purgeExpiredInvitations(now, 90);

    assertThat(purgedCount).isZero();
    verify(this.userInvitationsRepository).purgeExpiredAndRevokedBefore(expectedCutoff);
  }

  @Test
  @DisplayName("Should anonymize notification logs older than retention period")
  void shouldAnonymizeNotificationLogsOlderThanRetentionPeriod() {
    final OffsetDateTime now = OffsetDateTime.of(2026, 12, 24, 3, 30, 0, 0, ZoneOffset.UTC);
    final OffsetDateTime expectedCutoff = now.minusDays(365);
    when(this.notificationLogsRepository.anonymizeOlderThan(expectedCutoff, now)).thenReturn(42);

    final int anonymizedCount = this.useCase.anonymizeNotificationLogs(now, 365);

    assertThat(anonymizedCount).isEqualTo(42);
    verify(this.notificationLogsRepository).anonymizeOlderThan(expectedCutoff, now);
  }

  @Test
  @DisplayName("Should return zero when no notification logs match retention cutoff")
  void shouldReturnZeroWhenNoNotificationLogsToAnonymize() {
    final OffsetDateTime now = OffsetDateTime.of(2026, 12, 24, 3, 30, 0, 0, ZoneOffset.UTC);
    final OffsetDateTime expectedCutoff = now.minusDays(365);
    when(this.notificationLogsRepository.anonymizeOlderThan(expectedCutoff, now)).thenReturn(0);

    final int anonymizedCount = this.useCase.anonymizeNotificationLogs(now, 365);

    assertThat(anonymizedCount).isZero();
    verify(this.notificationLogsRepository).anonymizeOlderThan(expectedCutoff, now);
  }

  @Test
  @DisplayName("Should reject non-positive grace days for invitation cleanup")
  void shouldRejectNonPositiveGraceDays() {
    final OffsetDateTime now = OffsetDateTime.of(2026, 12, 24, 3, 0, 0, 0, ZoneOffset.UTC);

    assertThatThrownBy(() -> this.useCase.purgeExpiredInvitations(now, 0))
      .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> this.useCase.purgeExpiredInvitations(now, -10))
      .isInstanceOf(IllegalArgumentException.class);
    verify(this.userInvitationsRepository, never()).purgeExpiredAndRevokedBefore(any());
  }

  @Test
  @DisplayName("Should reject non-positive retention days for notification log anonymization")
  void shouldRejectNonPositiveRetentionDays() {
    final OffsetDateTime now = OffsetDateTime.of(2026, 12, 24, 3, 30, 0, 0, ZoneOffset.UTC);

    assertThatThrownBy(() -> this.useCase.anonymizeNotificationLogs(now, 0))
      .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> this.useCase.anonymizeNotificationLogs(now, -30))
      .isInstanceOf(IllegalArgumentException.class);
    verify(this.notificationLogsRepository, never()).anonymizeOlderThan(any(), any());
  }
}
