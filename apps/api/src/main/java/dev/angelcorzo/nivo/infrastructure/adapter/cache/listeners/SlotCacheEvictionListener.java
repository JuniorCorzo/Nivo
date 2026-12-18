package dev.angelcorzo.nivo.infrastructure.adapter.cache.listeners;

import dev.angelcorzo.nivo.domain.model.parkingtickets.events.TicketClosedEvent;
import dev.angelcorzo.nivo.infrastructure.adapter.cache.constants.CacheNames;
import dev.angelcorzo.nivo.infrastructure.adapter.cache.eviction.SafeCacheEvictor;
import dev.angelcorzo.nivo.infrastructure.entrypoint.rest.dashboard.sse.listeners.DashboardUpdateEvent;
import java.util.UUID;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Reactive cache eviction listener.
 *
 * <p>
 * Listens for domain events that alter parking slots or occupancy status and purges the corresponding cached
 * SlotSummary after transaction commit using strict tenant key formatting and graceful Redis error handling.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SlotCacheEvictionListener {

  @NonNull
  private final SafeCacheEvictor cacheEvictor;

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
  public void onDashboardUpdate(final DashboardUpdateEvent event) {
    if (event == null) {
      return;
    }
    evictSlotSummary(event.tenantId(), event.parkingId(), "DashboardUpdateEvent");
  }

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
  public void onTicketClosed(final TicketClosedEvent event) {
    if (event == null) {
      return;
    }
    evictSlotSummary(event.tenantId(), event.parkingId(), "TicketClosedEvent ticketId=" + event.ticketId());
  }

  private void evictSlotSummary(final UUID tenantId, final UUID parkingId, final String source) {
    if (tenantId == null || parkingId == null) {
      return;
    }
    log.debug("Invalidating SlotSummary cache for parkingId={} from {}", parkingId, source);
    this.cacheEvictor.evictForTenantNow(CacheNames.SLOT_SUMMARY, tenantId, parkingId);
  }
}
