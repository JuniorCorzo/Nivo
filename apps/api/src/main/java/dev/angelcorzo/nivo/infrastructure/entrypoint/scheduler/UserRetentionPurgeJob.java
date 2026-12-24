package dev.angelcorzo.nivo.infrastructure.entrypoint.scheduler;

import dev.angelcorzo.nivo.domain.usecase.user.PurgeDeletedUsersUseCase;
import dev.angelcorzo.nivo.infrastructure.adapter.metrics.BackendOperationsMetricsManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduled job that anonymizes soft-deleted user accounts after the configured retention grace period.
 *
 * <p>
 * Controlled by {@code nivo.retention.users.enabled}, {@code nivo.retention.users.grace-days}, and
 * {@code nivo.retention.users.cron}. Logs aggregate counts only and never emits personally identifiable information.
 *
 * <p>
 * <strong>Layer:</strong> Infrastructure (Entry Point - Scheduler)
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "nivo.retention.users", name = "enabled", havingValue = "true", matchIfMissing = true)
public class UserRetentionPurgeJob {

  private final PurgeDeletedUsersUseCase purgeDeletedUsersUseCase;
  private final BackendOperationsMetricsManager metricsManager;
  private final int graceDays;

  /**
   * Creates a new {@link UserRetentionPurgeJob}.
   *
   * @param purgeDeletedUsersUseCase
   *          Use case that performs the idempotent anonymization.
   * @param metricsManager
   *          Micrometer metrics manager for recording anonymized account counts.
   * @param graceDays
   *          Retention grace period in days before anonymization.
   */
  public UserRetentionPurgeJob(
    final PurgeDeletedUsersUseCase purgeDeletedUsersUseCase,
    final BackendOperationsMetricsManager metricsManager,
    @Value("${nivo.retention.users.grace-days:30}") final int graceDays) {
    this.purgeDeletedUsersUseCase = purgeDeletedUsersUseCase;
    this.metricsManager = metricsManager;
    this.graceDays = graceDays;
  }

  /**
   * Executes the scheduled user retention purge and emits count-only observability signals.
   */
  @Scheduled(cron = "${nivo.retention.users.cron:0 0 3 * * *}", zone = "UTC")
  public void purgeDeletedUsers() {
    final int anonymizedCount = this.purgeDeletedUsersUseCase.execute(this.graceDays);
    this.metricsManager.recordUsersAnonymized(anonymizedCount);
    log.info("User retention purge completed: anonymizedCount={}, graceDays={}", anonymizedCount, this.graceDays);
  }
}
