package dev.angelcorzo.nivo.infrastructure.entrypoint.scheduler;

import dev.angelcorzo.nivo.domain.model.parkingtickets.valueobjects.TicketRetentionResult;
import dev.angelcorzo.nivo.domain.usecase.ticket.EnforceTicketRetentionUseCase;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduled job enforcing retention cleanup for expired ticket vehicle photos and PII anonymization.
 */
@Slf4j
@Component
public class TicketRetentionScheduler {

  private final EnforceTicketRetentionUseCase enforceTicketRetentionUseCase;
  private final int photoRetentionDays;
  private final int piiRetentionDays;

  public TicketRetentionScheduler(
    final EnforceTicketRetentionUseCase enforceTicketRetentionUseCase,
    @Value("${nivo.retention.tickets.photo-retention-days:90}") final int photoRetentionDays,
    @Value("${nivo.retention.tickets.pii-retention-days:730}") final int piiRetentionDays) {
    this.enforceTicketRetentionUseCase = enforceTicketRetentionUseCase;
    this.photoRetentionDays = photoRetentionDays;
    this.piiRetentionDays = piiRetentionDays;
  }

  /**
   * Runs the ticket retention policy on the configured cron schedule and logs aggregate counts without PII.
   */
  @Scheduled(cron = "${nivo.retention.tickets.cron:0 0 3 * * *}")
  public void runTicketRetention() {
    final TicketRetentionResult result = this.enforceTicketRetentionUseCase.execute(
      this.photoRetentionDays, this.piiRetentionDays);
    log.info("Ticket retention completed: clearedPhotos={}, anonymizedTickets={}",
      result.clearedPhotos(), result.anonymizedTickets());
  }
}
