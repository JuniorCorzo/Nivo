package dev.angelcorzo.nivo.domain.usecase.payment.strategies;

import dev.angelcorzo.nivo.domain.model.commons.result.Result;
import dev.angelcorzo.nivo.domain.model.parkingtickets.ParkingTickets;
import dev.angelcorzo.nivo.domain.model.parkingtickets.gateways.ParkingTicketsRepository;
import dev.angelcorzo.nivo.domain.model.payments.Payments;
import dev.angelcorzo.nivo.domain.model.payments.enums.PaymentsMethods;
import dev.angelcorzo.nivo.domain.model.payments.exceptions.PaymentError;
import dev.angelcorzo.nivo.domain.model.payments.factories.PaymentFactory;
import dev.angelcorzo.nivo.domain.model.payments.gateways.PaymentsRepository;
import dev.angelcorzo.nivo.domain.model.transactions.Transactions;
import dev.angelcorzo.nivo.domain.model.transactions.enums.TransactionStatus;
import dev.angelcorzo.nivo.domain.model.transactions.gateways.TransactionsRepository;
import dev.angelcorzo.nivo.domain.usecase.notification.notifier.PaymentNotifier;
import dev.angelcorzo.nivo.domain.usecase.notification.notifier.TicketNotifier;
import dev.angelcorzo.nivo.domain.usecase.payment.strategies.commands.PaymentCommand;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;

/**
 * {@link PaymentStrategy} for cash ({@code EFFECTIVE}) checkouts: records the paid payment, closes the ticket
 * immediately, logs an approved transaction, and dispatches ticket/payment notifications.
 */
@RequiredArgsConstructor
public class EffectivePaymentStrategy implements PaymentStrategy {
  private final PaymentsRepository paymentsRepository;
  private final ParkingTicketsRepository parkingTicketsRepository;
  private final TransactionsRepository transactionsRepository;
  private final PaymentNotifier paymentNotifier;
  private final TicketNotifier ticketNotifier;

  @Override
  public Result<Payments, PaymentError> processPayment(PaymentCommand command) {
    final BigDecimal amountToCharge = command.amounts().getTotal();
    final Payments payment = PaymentFactory.registerEffective(command.ticket(), amountToCharge);

    return this.paymentsRepository.processPayment(payment)
      .flatMap(this::handlerSuccess)
      .onSuccess(this::registerTransaction)
      .onSuccess(this::sendNotifications);
  }

  private Result<Payments, PaymentError> handlerSuccess(Payments payment) {
    try {
      this.parkingTicketsRepository.prepareCheckout(payment.getParkingTicket().getId(), payment.getAmount());

      final ParkingTickets closedTicket = this.parkingTicketsRepository.closeTicket(
        payment.getParkingTicket().getId());
      if (closedTicket != null) {
        payment.setParkingTicket(closedTicket);
      }

      return Result.success(payment);
    } catch (Exception e) {
      return Result.failure(new PaymentError.DatabaseError(e.getMessage()));
    }
  }

  private void sendNotifications(Payments payment) {
    this.ticketNotifier.notifyTicketClosed(payment.getParkingTicket(), false);
    this.paymentNotifier.notifyPaymentCompleted(payment);
  }

  private void registerTransaction(Payments payment) {
    Transactions transaction = Transactions.builder()
      .payment(payment)
      .amount(payment.getAmount())
      .currency("COP")
      .paymentProvider(payment.getPaymentMethod() != null ? payment.getPaymentMethod().name()
        : PaymentsMethods.EFFECTIVE.name())
      .supplierRef("EFF-" + payment.getId())
      .status(TransactionStatus.APPROVED)
      .build();

    this.transactionsRepository.save(transaction);
  }
}
