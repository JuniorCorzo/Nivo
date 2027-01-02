package dev.angelcorzo.nivo.domain.usecase.notification.notifier;

import dev.angelcorzo.nivo.domain.model.parkingtickets.ParkingTickets;

/** Generic collaborator to dispatch parking-ticket-related notifications. */
public interface TicketNotifier {
  void notifyTicketOpened(ParkingTickets ticket);

  void notifyTicketClosed(ParkingTickets ticket);

  default void notifyTicketClosed(final ParkingTickets ticket, final boolean includeWhatsApp) {
    this.notifyTicketClosed(ticket);
  }
}
