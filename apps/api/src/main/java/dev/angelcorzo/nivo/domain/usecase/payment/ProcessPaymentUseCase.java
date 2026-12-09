package dev.angelcorzo.nivo.domain.usecase.payment;

import dev.angelcorzo.nivo.domain.model.parkingtickets.ParkingTickets;
import dev.angelcorzo.nivo.domain.model.parkingtickets.gateways.ParkingTicketsRepository;
import dev.angelcorzo.nivo.domain.model.payments.Payments;
import dev.angelcorzo.nivo.domain.model.payments.enums.PaymentStatus;
import dev.angelcorzo.nivo.domain.model.payments.exceptions.PaymentError;
import dev.angelcorzo.nivo.domain.model.payments.exceptions.ProcessPaymentException;
import dev.angelcorzo.nivo.domain.model.payments.gateways.PaymentProviderGateway;
import dev.angelcorzo.nivo.domain.model.payments.gateways.PaymentsRepository;
import dev.angelcorzo.nivo.domain.model.payments.valueobject.check_out.CheckOut;
import dev.angelcorzo.nivo.domain.model.transactions.gateways.TransactionsRepository;
import dev.angelcorzo.nivo.domain.usecase.notification.notifier.PaymentNotifier;
import dev.angelcorzo.nivo.domain.usecase.notification.notifier.TicketNotifier;
import dev.angelcorzo.nivo.domain.usecase.payment.strategies.PaymentStrategyFactory;
import dev.angelcorzo.nivo.domain.usecase.payment.strategies.commands.PaymentCommand;
import dev.angelcorzo.nivo.domain.usecase.rate.dtos.PriceDetailed;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProcessPaymentUseCase {
  private final PaymentsRepository paymentsRepository;
  private final ParkingTicketsRepository parkingTicketsRepository;
  private final PaymentProviderGateway paymentProviderGateway;
  private final TransactionsRepository transactionsRepository;
  private final PaymentNotifier paymentNotifier;
  private final TicketNotifier ticketNotifier;

  public Payments execute(final ParkingTickets ticket, final PriceDetailed amounts, final CheckOut command) {
    return this.paymentsRepository.findByParkingTicketId(ticket.getId())
      .filter(payment -> payment.getStatus() == PaymentStatus.PAID)
      .orElseGet(() -> this.processNewPaymentIntent(ticket, amounts, command));
  }

  private Payments processNewPaymentIntent(
    final ParkingTickets ticket, final PriceDetailed amounts, final CheckOut command) {
    if (command.paymentMethod().isProviderMethod() && !this.paymentProviderGateway.isEnabled()) {
      throw new ProcessPaymentException(
        new PaymentError.ProviderValidation("Payment module is disabled in this environment"));
    }

    return PaymentStrategyFactory
      .getPaymentStrategy(command.paymentMethod(), paymentsRepository, parkingTicketsRepository,
        paymentProviderGateway, transactionsRepository, paymentNotifier, ticketNotifier)
      .processPayment(PaymentCommand.of(ticket, amounts, command))
      .orElseThrow(ProcessPaymentException::new);
  }
}
