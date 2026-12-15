package dev.angelcorzo.nivo.domain.model.parkingtickets.events;

import java.util.UUID;

/**
 * Domain event published when a parking ticket is closed and its associated slot is released.
 */
public record TicketClosedEvent(UUID ticketId, UUID tenantId, UUID parkingId) {
}
