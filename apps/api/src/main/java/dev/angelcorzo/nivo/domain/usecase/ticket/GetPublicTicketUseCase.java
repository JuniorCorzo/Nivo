package dev.angelcorzo.nivo.domain.usecase.ticket;

import dev.angelcorzo.nivo.domain.model.parkingtickets.ParkingTicketNotFound;
import dev.angelcorzo.nivo.domain.model.parkingtickets.ParkingTickets;
import dev.angelcorzo.nivo.domain.model.parkingtickets.gateways.ParkingTicketsRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/**
 * Retrieves a parking ticket by its UUID for unauthenticated public driver lookup.
 */
@RequiredArgsConstructor
public class GetPublicTicketUseCase {
  private final ParkingTicketsRepository parkingTicketsRepository;

  /**
   * Fetches the parking ticket identified by {@code ticketId}.
   *
   * @param ticketId
   *          parking ticket UUID
   * @return matching parking ticket
   * @throws ParkingTicketNotFound
   *           if no ticket exists for {@code ticketId}
   */
  public ParkingTickets execute(final UUID ticketId) {
    return this.parkingTicketsRepository.findById(ticketId).orElseThrow(() -> new ParkingTicketNotFound(ticketId));
  }
}
