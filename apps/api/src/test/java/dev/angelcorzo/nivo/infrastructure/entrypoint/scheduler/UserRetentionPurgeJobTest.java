package dev.angelcorzo.nivo.infrastructure.entrypoint.scheduler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.angelcorzo.nivo.domain.usecase.user.PurgeDeletedUsersUseCase;
import dev.angelcorzo.nivo.infrastructure.adapter.metrics.BackendOperationsMetricsManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserRetentionPurgeJob Tests")
class UserRetentionPurgeJobTest {

  @Mock
  private PurgeDeletedUsersUseCase purgeDeletedUsersUseCase;

  @Mock
  private BackendOperationsMetricsManager metricsManager;

  @Test
  @DisplayName("Should execute purge use case with configured grace days and record anonymized count metric")
  void shouldExecutePurgeAndRecordMetric() {
    when(purgeDeletedUsersUseCase.execute(30)).thenReturn(3);
    final UserRetentionPurgeJob job = new UserRetentionPurgeJob(purgeDeletedUsersUseCase, metricsManager, 30);

    job.purgeDeletedUsers();

    verify(purgeDeletedUsersUseCase).execute(30);
    verify(metricsManager).recordUsersAnonymized(3);
  }

  @Test
  @DisplayName("Should pass custom grace days and still notify metrics manager when count is zero")
  void shouldUseCustomGraceDays() {
    when(purgeDeletedUsersUseCase.execute(45)).thenReturn(0);
    final UserRetentionPurgeJob job = new UserRetentionPurgeJob(purgeDeletedUsersUseCase, metricsManager, 45);

    job.purgeDeletedUsers();

    verify(purgeDeletedUsersUseCase).execute(45);
    verify(metricsManager).recordUsersAnonymized(0);
  }

  @Test
  @DisplayName("Should declare ConditionalOnProperty and Scheduled annotations with expected property names")
  void shouldDeclareExpectedSpringAnnotations() throws NoSuchMethodException {
    final ConditionalOnProperty conditional = UserRetentionPurgeJob.class.getAnnotation(ConditionalOnProperty.class);
    assertThat(conditional).isNotNull();
    assertThat(conditional.prefix()).isEqualTo("nivo.retention.users");
    assertThat(conditional.name()).containsExactly("enabled");
    assertThat(conditional.havingValue()).isEqualTo("true");
    assertThat(conditional.matchIfMissing()).isTrue();

    final Scheduled scheduled = UserRetentionPurgeJob.class.getMethod("purgeDeletedUsers")
      .getAnnotation(Scheduled.class);
    assertThat(scheduled).isNotNull();
    assertThat(scheduled.cron()).isEqualTo("${nivo.retention.users.cron:0 0 3 * * *}");
    assertThat(scheduled.zone()).isEqualTo("UTC");
  }
}
