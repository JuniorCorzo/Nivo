package dev.angelcorzo.nivo.infrastructure.adapter.cache.listeners;

import dev.angelcorzo.nivo.domain.model.parkingtickets.events.TicketClosedEvent;
import dev.angelcorzo.nivo.infrastructure.adapter.cache.constants.CacheNames;
import dev.angelcorzo.nivo.infrastructure.adapter.cache.eviction.SafeCacheEvictor;
import dev.angelcorzo.nivo.infrastructure.entrypoint.rest.dashboard.sse.listeners.DashboardUpdateEvent;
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

  private final SafeCacheEvictor cacheEvictor;

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
  public void onDashboardUpdate(final DashboardUpdateEvent event) {
    if (event == null || event.parkingId() == null || event.tenantId() == null) {
      return;
    }
    log.debug("Invalidating SlotSummary cache for parkingId={} from DashboardUpdateEvent", event.parkingId());
    this.cacheEvictor.evictForTenantNow(CacheNames.SLOT_SUMMARY, event.tenantId(), event.parkingId());
  }

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
  public void onTicketClosed(final TicketClosedEvent event) {
    if (event == null || event.parkingId() == null || event.tenantId() == null) {
      return;
    }
    log.debug("Invalidating SlotSummary cache for parkingId={} from TicketClosedEvent ticketId={}",
      event.parkingId(), event.ticketId());
    this.cacheEvictor.evictForTenantNow(CacheNames.SLOT_SUMMARY, event.tenantId(), event.parkingId());
  }
}
