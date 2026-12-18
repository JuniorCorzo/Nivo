package dev.angelcorzo.nivo.infrastructure.adapter.cache.listeners;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import dev.angelcorzo.nivo.domain.model.parkingtickets.events.TicketClosedEvent;
import dev.angelcorzo.nivo.infrastructure.adapter.cache.constants.CacheNames;
import dev.angelcorzo.nivo.infrastructure.adapter.cache.eviction.SafeCacheEvictor;
import dev.angelcorzo.nivo.infrastructure.entrypoint.rest.dashboard.sse.listeners.DashboardUpdateEvent;
import java.lang.reflect.Method;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@DisplayName("SlotCacheEvictionListener Unit Tests")
class SlotCacheEvictionListenerTest {

  private SafeCacheEvictor cacheEvictor;
  private SlotCacheEvictionListener listener;

  @BeforeEach
  void setUp() {
    cacheEvictor = mock(SafeCacheEvictor.class);
    listener = new SlotCacheEvictionListener(cacheEvictor);
  }

  @Test
  @DisplayName("Should evict slot summary cache when DashboardUpdateEvent has tenantId and parkingId")
  void shouldEvictSlotSummaryCacheWhenDashboardUpdateEventPresent() {
    final UUID tenantId = UUID.randomUUID();
    final UUID parkingId = UUID.randomUUID();
    final DashboardUpdateEvent event = new DashboardUpdateEvent(tenantId, parkingId, "UPDATE", "data");

    listener.onDashboardUpdate(event);

    verify(cacheEvictor).evictForTenantNow(CacheNames.SLOT_SUMMARY, tenantId, parkingId);
  }

  @Test
  @DisplayName("Should not evict cache when DashboardUpdateEvent is null or missing IDs")
  void shouldNotEvictWhenDashboardUpdateEventInvalid() {
    listener.onDashboardUpdate(null);
    listener.onDashboardUpdate(new DashboardUpdateEvent(UUID.randomUUID(), null, "UPDATE", "data"));
    listener.onDashboardUpdate(new DashboardUpdateEvent(null, UUID.randomUUID(), "UPDATE", "data"));

    verifyNoInteractions(cacheEvictor);
  }

  @Test
  @DisplayName("Should evict slot summary cache when TicketClosedEvent has tenantId and parkingId")
  void shouldEvictSlotSummaryCacheOnTicketClosedEvent() {
    final UUID ticketId = UUID.randomUUID();
    final UUID tenantId = UUID.randomUUID();
    final UUID parkingId = UUID.randomUUID();
    final TicketClosedEvent event = new TicketClosedEvent(ticketId, tenantId, parkingId);

    listener.onTicketClosed(event);

    verify(cacheEvictor).evictForTenantNow(CacheNames.SLOT_SUMMARY, tenantId, parkingId);
  }

  @Test
  @DisplayName("Should not evict cache when TicketClosedEvent is null or missing IDs")
  void shouldNotEvictWhenTicketClosedEventInvalid() {
    listener.onTicketClosed(null);
    listener.onTicketClosed(new TicketClosedEvent(UUID.randomUUID(), UUID.randomUUID(), null));
    listener.onTicketClosed(new TicketClosedEvent(UUID.randomUUID(), null, UUID.randomUUID()));

    verifyNoInteractions(cacheEvictor);
  }

  @Test
  @DisplayName("Should bind TicketClosedEvent and DashboardUpdateEvent listeners to AFTER_COMMIT with fallback")
  void shouldUseTransactionalEventListenerAfterCommit() throws NoSuchMethodException {
    final Method onTicketClosed = SlotCacheEvictionListener.class.getMethod("onTicketClosed", TicketClosedEvent.class);
    final TransactionalEventListener ticketAnnotation = onTicketClosed.getAnnotation(TransactionalEventListener.class);
    assertThat(ticketAnnotation).isNotNull();
    assertThat(ticketAnnotation.phase()).isEqualTo(TransactionPhase.AFTER_COMMIT);
    assertThat(ticketAnnotation.fallbackExecution()).isTrue();

    final Method onDashboardUpdate = SlotCacheEvictionListener.class.getMethod("onDashboardUpdate",
      DashboardUpdateEvent.class);
    final TransactionalEventListener dashboardAnnotation = onDashboardUpdate
      .getAnnotation(TransactionalEventListener.class);
    assertThat(dashboardAnnotation).isNotNull();
    assertThat(dashboardAnnotation.phase()).isEqualTo(TransactionPhase.AFTER_COMMIT);
    assertThat(dashboardAnnotation.fallbackExecution()).isTrue();
  }
}
