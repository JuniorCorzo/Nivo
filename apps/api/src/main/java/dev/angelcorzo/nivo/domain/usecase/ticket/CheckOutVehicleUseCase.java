package dev.angelcorzo.nivo.domain.usecase.ticket;

import dev.angelcorzo.nivo.domain.model.authentication.gateway.AuthenticationContextGateway;
import dev.angelcorzo.nivo.domain.model.commons.utils.TenantOwnershipValidator;
import dev.angelcorzo.nivo.domain.model.parkingtickets.ParkingTickets;
import dev.angelcorzo.nivo.domain.model.parkingtickets.enums.ParkingTicketStatus;
import dev.angelcorzo.nivo.domain.model.parkingtickets.gateways.ParkingTicketsRepository;
import dev.angelcorzo.nivo.domain.model.payments.Payments;
import dev.angelcorzo.nivo.domain.model.payments.exceptions.PaymentError;
import dev.angelcorzo.nivo.domain.model.payments.exceptions.ProcessPaymentException;
import dev.angelcorzo.nivo.domain.model.payments.valueobject.check_out.CheckOut;
import dev.angelcorzo.nivo.domain.usecase.payment.ProcessPaymentUseCase;
import dev.angelcorzo.nivo.domain.usecase.rate.CalculateRateUseCase;
import dev.angelcorzo.nivo.domain.usecase.rate.dtos.PriceDetailed;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/**
 * Orchestrates vehicle check-out: validates multi-tenant ownership and {@code OPEN} ticket status, computes the
 * itemized fee via {@link CalculateRateUseCase}, and delegates payment execution to {@link ProcessPaymentUseCase}.
 */
@RequiredArgsConstructor
public class CheckOutVehicleUseCase {
  private final ProcessPaymentUseCase processPayment;
  private final CalculateRateUseCase calculateRateUseCase;
  private final ParkingTicketsRepository parkingTicketsRepository;
  private final AuthenticationContextGateway authenticationContext;

  /**
   * Checks out an {@code OPEN} parking ticket and initiates or completes its payment.
   *
   * @param command
   *          checkout request specifying ticket ID, payment method, and receipt delivery channel
   * @return persisted payment record
   * @throws ProcessPaymentException
   *           if the ticket is missing, belongs to another tenant, is not {@code OPEN}, or payment processing fails
   */
  public Payments execute(CheckOut command) {
    final UUID ticketId = command.ticketId();
    final ParkingTickets ticket = this.parkingTicketsRepository.findById(ticketId)
      .orElseThrow(() -> new ProcessPaymentException(new PaymentError.TicketNotFound(ticketId)));

    final UUID currentTenantId = this.authenticationContext != null
      && this.authenticationContext.getCurrentTenantId() != null
        ? this.authenticationContext.getCurrentTenantId()
        : command.tenantId();

    TenantOwnershipValidator.validate(
      currentTenantId,
      ticket.getTenant(),
      () -> new ProcessPaymentException(new PaymentError.TicketNotFound(ticketId)));

    if (ticket.getStatus() != ParkingTicketStatus.OPEN) {
      throw new ProcessPaymentException(new PaymentError.Duplicate(ticketId));
    }

    final PriceDetailed amounts = this.calculateRateUseCase.execute(command.ticketId());
    return this.processPayment.execute(ticket, amounts, command);
  }
}
