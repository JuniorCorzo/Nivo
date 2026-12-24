package dev.angelcorzo.nivo.infrastructure.entrypoint.scheduler;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.angelcorzo.nivo.domain.model.parkingtickets.valueobjects.TicketRetentionResult;
import dev.angelcorzo.nivo.domain.usecase.ticket.EnforceTicketRetentionUseCase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("TicketRetentionScheduler Unit Tests")
class TicketRetentionSchedulerTest {

  @Test
  @DisplayName("Should delegate scheduled run to EnforceTicketRetentionUseCase with configured days")
  void shouldDelegateToUseCaseWithConfiguredDays() {
    final EnforceTicketRetentionUseCase useCase = mock(EnforceTicketRetentionUseCase.class);
    when(useCase.execute(90, 730)).thenReturn(new TicketRetentionResult(3, 5));

    final TicketRetentionScheduler scheduler = new TicketRetentionScheduler(useCase, 90, 730);
    scheduler.runTicketRetention();

    verify(useCase).execute(90, 730);
  }
}
