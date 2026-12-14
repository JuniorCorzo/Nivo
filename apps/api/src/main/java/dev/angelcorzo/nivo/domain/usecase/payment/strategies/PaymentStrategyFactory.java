package dev.angelcorzo.nivo.domain.usecase.payment.strategies;

import dev.angelcorzo.nivo.domain.model.parkingtickets.gateways.ParkingTicketsRepository;
import dev.angelcorzo.nivo.domain.model.payments.enums.PaymentsMethods;
import dev.angelcorzo.nivo.domain.model.payments.gateways.PaymentProviderGateway;
import dev.angelcorzo.nivo.domain.model.payments.gateways.PaymentsRepository;
import dev.angelcorzo.nivo.domain.model.transactions.gateways.TransactionsRepository;
import dev.angelcorzo.nivo.domain.usecase.notification.notifier.PaymentNotifier;
import dev.angelcorzo.nivo.domain.usecase.notification.notifier.TicketNotifier;
import lombok.NoArgsConstructor;

/**
 * Factory resolving the concrete {@link PaymentStrategy} implementation for a given {@link PaymentsMethods} value.
 */
@NoArgsConstructor(access = lombok.AccessLevel.PRIVATE)
public class PaymentStrategyFactory {
  /**
   * Instantiates the {@link PaymentStrategy} corresponding to {@code method}.
   *
   * @param method
   *          requested payment method
   * @param paymentsRepository
   *          payments persistence gateway
   * @param parkingTicketsRepository
   *          parking tickets persistence gateway
   * @param paymentProviderGateway
   *          external digital payment provider gateway
   * @param transactionsRepository
   *          transactions persistence gateway
   * @param notifier
   *          payment notification publisher
   * @param ticketNotifier
   *          ticket notification publisher
   * @return strategy implementation for {@code method}
   */
  public static PaymentStrategy getPaymentStrategy(PaymentsMethods method, PaymentsRepository paymentsRepository,
    ParkingTicketsRepository parkingTicketsRepository, PaymentProviderGateway paymentProviderGateway,
    TransactionsRepository transactionsRepository, PaymentNotifier notifier, TicketNotifier ticketNotifier) {
    return switch (method) {
      case EFFECTIVE -> new EffectivePaymentStrategy(paymentsRepository, parkingTicketsRepository,
        transactionsRepository, notifier, ticketNotifier);
      case PAY_LINK -> new PayLinkPaymentStrategy(paymentsRepository, parkingTicketsRepository,
        paymentProviderGateway, notifier);
    };
  }
}
