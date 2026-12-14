package dev.angelcorzo.nivo.domain.usecase.rate.engine;

import dev.angelcorzo.nivo.domain.model.commons.exceptions.InvalidDomainException;
import java.time.Duration;
import java.time.OffsetDateTime;

/**
 * Validated, non-negative stay interval between vehicle {@code entryTime} and {@code exitTime}.
 *
 * @param entryTime
 *          non-null vehicle check-in timestamp
 * @param exitTime
 *          non-null check-out or calculation timestamp, never before {@code entryTime}
 * @param duration
 *          elapsed duration (computed automatically when {@code null})
 */
public record StayInterval(OffsetDateTime entryTime, OffsetDateTime exitTime, Duration duration) {
  public StayInterval {
    if (entryTime == null || exitTime == null) {
      throw new InvalidDomainException("Entry time and exit time cannot be null");
    }
    if (exitTime.isBefore(entryTime)) {
      throw new InvalidDomainException("Exit time cannot be before entry time");
    }
    if (duration == null) {
      duration = Duration.between(entryTime, exitTime);
    }
  }

  public static StayInterval of(OffsetDateTime entryTime, OffsetDateTime exitTime) {
    if (entryTime == null || exitTime == null) {
      throw new InvalidDomainException("Entry time and exit time cannot be null");
    }
    if (exitTime.isBefore(entryTime)) {
      throw new InvalidDomainException("Exit time cannot be before entry time");
    }
    return new StayInterval(entryTime, exitTime, Duration.between(entryTime, exitTime));
  }

  public long toMinutes() {
    return duration.toMinutes();
  }
}
