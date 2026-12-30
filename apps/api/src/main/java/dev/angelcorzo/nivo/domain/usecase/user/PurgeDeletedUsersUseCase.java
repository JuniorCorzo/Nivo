package dev.angelcorzo.nivo.domain.usecase.user;

import dev.angelcorzo.nivo.domain.model.users.gateways.UsersRepository;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import lombok.RequiredArgsConstructor;

/**
 * Use case for anonymizing soft-deleted user accounts whose retention grace period has elapsed.
 *
 * <p>
 * Preserves referential integrity for audit and reporting while replacing personally identifiable fields in an
 * idempotent repository update.
 *
 * <p>
 * <strong>Layer:</strong> Application (Use Case)
 *
 * <p>
 * <strong>Responsibility:</strong> Compute the retention cutoff timestamp and trigger batch anonymization.
 */
@RequiredArgsConstructor
public class PurgeDeletedUsersUseCase {

  private final UsersRepository usersRepository;
  private final Clock clock;

  /**
   * Anonymizes all soft-deleted users whose {@code deleted_at} timestamp is at least {@code graceDays} days in the past
   * and that have not yet been anonymized.
   *
   * @param graceDays
   *          Number of retention grace days before anonymization (must not be negative).
   * @return The number of user accounts anonymized.
   * @throws IllegalArgumentException
   *           if {@code graceDays} is negative.
   */
  public int execute(final int graceDays) {
    if (graceDays < 0) {
      throw new IllegalArgumentException("graceDays must not be negative");
    }

    final OffsetDateTime now = OffsetDateTime.ofInstant(this.clock.instant(), ZoneOffset.UTC);
    final OffsetDateTime cutoff = now.minusDays(graceDays);
    return this.usersRepository.anonymizeDeletedUsersBefore(cutoff, now);
  }
}
