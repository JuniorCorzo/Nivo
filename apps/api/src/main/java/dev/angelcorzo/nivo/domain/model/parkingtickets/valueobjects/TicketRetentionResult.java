package dev.angelcorzo.nivo.domain.model.parkingtickets.valueobjects;

/**
 * Summary counts returned by a single ticket retention run.
 *
 * @param clearedPhotos
 *          number of expired tickets whose vehicle photo reference was cleared
 * @param anonymizedTickets
 *          number of expired tickets whose license plate and phone number were anonymized
 */
public record TicketRetentionResult(int clearedPhotos, int anonymizedTickets) {
}
