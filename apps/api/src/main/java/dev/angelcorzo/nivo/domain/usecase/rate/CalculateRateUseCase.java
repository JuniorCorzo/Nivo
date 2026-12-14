package dev.angelcorzo.nivo.domain.usecase.rate;

import dev.angelcorzo.nivo.domain.model.authentication.gateway.AuthenticationContextGateway;
import dev.angelcorzo.nivo.domain.model.parkinglots.ParkingLotPolicy;
import dev.angelcorzo.nivo.domain.model.parkinglots.ParkingLots;
import dev.angelcorzo.nivo.domain.model.parkinglots.gateways.ParkingLotsRepository;
import dev.angelcorzo.nivo.domain.model.parkinglots.valueobject.ParkingLotsReference;
import dev.angelcorzo.nivo.domain.model.parkingtickets.ParkingTicketNotFound;
import dev.angelcorzo.nivo.domain.model.parkingtickets.ParkingTickets;
import dev.angelcorzo.nivo.domain.model.parkingtickets.gateways.ParkingTicketsRepository;
import dev.angelcorzo.nivo.domain.model.rates.valueobject.RateReference;
import dev.angelcorzo.nivo.domain.model.slots.Slots;
import dev.angelcorzo.nivo.domain.model.slots.gateways.SlotsRepository;
import dev.angelcorzo.nivo.domain.usecase.rate.dtos.PriceDetailed;
import dev.angelcorzo.nivo.domain.usecase.rate.engine.PricingContext;
import dev.angelcorzo.nivo.domain.usecase.rate.engine.PricingEngine;
import dev.angelcorzo.nivo.domain.usecase.rate.engine.StayInterval;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/**
 * Calculates the itemized parking fee for an active or closing ticket by resolving its parking lot policy and running
 * the {@link PricingEngine} pipeline against the elapsed stay duration.
 */
@RequiredArgsConstructor
public class CalculateRateUseCase {
  private final ParkingTicketsRepository parkingTicketsRepository;
  private final ParkingLotsRepository parkingLotsRepository;
  private final SlotsRepository slotsRepository;
  private final AuthenticationContextGateway authenticationContextGateway;
  private final PricingEngine pricingEngine;
  private final Clock clock;

  /**
   * Calculates the current itemized price for the given ticket, resolving the parking lot policy from the ticket's
   * slot.
   *
   * @param ticketId
   *          parking ticket identifier
   * @return itemized price breakdown
   * @throws ParkingTicketNotFound
   *           if no ticket exists for {@code ticketId}
   */
  public PriceDetailed execute(UUID ticketId) {
    final ParkingTickets parkingTicket = this.parkingTicketsRepository.findById(ticketId)
      .orElseThrow(() -> new ParkingTicketNotFound(ticketId));

    UUID parkingId = parkingTicket.getSlot() != null ? resolveParkingIdFromTicket(parkingTicket) : null;
    return calculate(parkingTicket, parkingId);
  }

  /**
   * Calculates the current itemized price for the given ticket using an explicit parking lot ID to load its policy.
   *
   * @param ticketId
   *          parking ticket identifier
   * @param parkingLotId
   *          parking lot identifier used to resolve {@link ParkingLotPolicy}
   * @return itemized price breakdown
   * @throws ParkingTicketNotFound
   *           if no ticket exists for {@code ticketId}
   */
  public PriceDetailed execute(UUID ticketId, UUID parkingLotId) {
    final ParkingTickets parkingTicket = this.parkingTicketsRepository.findById(ticketId)
      .orElseThrow(() -> new ParkingTicketNotFound(ticketId));

    return calculate(parkingTicket, parkingLotId);
  }

  private PriceDetailed calculate(ParkingTickets parkingTicket, UUID parkingLotId) {
    ParkingLotPolicy policy = ParkingLotPolicy.defaults();
    if (parkingLotId != null) {
      policy = this.parkingLotsRepository.findById(parkingLotId)
        .map(ParkingLots::getPolicy)
        .orElse(ParkingLotPolicy.defaults());
    }

    final String tenantName = this.authenticationContextGateway.getCurrentTenant() != null
      ? this.authenticationContextGateway.getCurrentTenant().getCompanyName() : "Nivo Parking";
    final RateReference rate = parkingTicket.getRate();
    final StayInterval stayInterval = StayInterval.of(parkingTicket.getEntryTime(), OffsetDateTime.now(this.clock));

    final PricingContext context = PricingContext.of(rate, policy, stayInterval);

    return this.pricingEngine.calculate(context, tenantName);
  }

  private UUID resolveParkingIdFromTicket(final ParkingTickets ticket) {
    if (ticket.getSlot() != null && ticket.getSlot().id() != null) {
      return this.slotsRepository.findById(ticket.getSlot().id())
        .map(Slots::getParking)
        .map(ParkingLotsReference::id)
        .orElse(null);
    }
    return null;
  }
}
