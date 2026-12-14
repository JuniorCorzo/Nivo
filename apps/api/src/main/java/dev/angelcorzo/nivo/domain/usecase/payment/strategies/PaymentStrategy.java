package dev.angelcorzo.nivo.domain.usecase.payment.strategies;

import dev.angelcorzo.nivo.domain.model.commons.result.Result;
import dev.angelcorzo.nivo.domain.model.payments.Payments;
import dev.angelcorzo.nivo.domain.model.payments.exceptions.PaymentError;
import dev.angelcorzo.nivo.domain.usecase.payment.strategies.commands.PaymentCommand;

/**
 * Strategy contract for executing a ticket checkout payment via a specific payment method (e.g. cash or payment link).
 */
public interface PaymentStrategy {
  /**
   * Processes the checkout payment and returns either the persisted {@link Payments} record or a domain
   * {@link PaymentError}.
   *
   * @param command
   *          bundled ticket, calculated price breakdown, and checkout request
   * @return success with the payment aggregate, or failure with the domain error
   */
  Result<Payments, PaymentError> processPayment(PaymentCommand command);
}
