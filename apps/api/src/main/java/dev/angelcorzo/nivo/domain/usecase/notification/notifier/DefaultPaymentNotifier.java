package dev.angelcorzo.nivo.domain.usecase.notification.notifier;

import dev.angelcorzo.nivo.domain.model.authentication.gateway.AuthenticationContextGateway;
import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationEvents;
import dev.angelcorzo.nivo.domain.model.commons.notifications.valueobjects.PaymentCheckoutData;
import dev.angelcorzo.nivo.domain.model.commons.notifications.valueobjects.PaymentCompletedData;
import dev.angelcorzo.nivo.domain.model.commons.valueobjects.AppProperties;
import dev.angelcorzo.nivo.domain.model.payments.Payments;
import dev.angelcorzo.nivo.domain.model.payments.enums.PaymentsMethods;
import dev.angelcorzo.nivo.domain.usecase.notification.SendNotificationsUseCase;
import dev.angelcorzo.nivo.domain.usecase.rate.dtos.PriceDetailed;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class DefaultPaymentNotifier implements PaymentNotifier {
  private final SendNotificationsUseCase sendNotificationsUseCase;
  private final AppProperties appProperties;
  private final AuthenticationContextGateway authenticationContextGateway;

  @Override
  public void notifyPaymentCheckout(final Payments payment, final PriceDetailed priceDetailed,
    final String description) {
    if (payment == null || payment.getTenant() == null) {
      return;
    }

    final String ticketPhone = payment.getParkingTicket() != null
      ? payment.getParkingTicket().getPhoneNumber()
      : null;

    NotificationDispatchSupport.dispatch(
      this.sendNotificationsUseCase,
      NotificationEvents.PAYMENT_CHECKOUT,
      payment.getTenant().id(),
      payment.getUser(),
      ticketPhone,
      this.authenticationContextGateway,
      () -> {
        final List<PaymentCheckoutData.Item> items = priceDetailed.getBreakpoint()
          .stream()
          .map(breakpoint -> PaymentCheckoutData.Item.builder()
            .name(breakpoint.concept())
            .amount(breakpoint.amount().toPlainString())
            .build())
          .toList();

        return PaymentCheckoutData.builder()
          .userName(NotificationDispatchSupport.resolveUserName(payment.getUser()))
          .paymentReference(payment.getExternalPaymentId())
          .paymentAmount(payment.getAmount().toPlainString())
          .paymentCurrency(this.appProperties.getCurrency())
          .items(items)
          .dueDate(NotificationDisplayFormatter.formatDateTime(payment.getCheckoutExpiresAt()))
          .ctaUrl(payment.getCheckoutUrl())
          .companyName(this.appProperties.getCompanyName())
          .supportUrl(this.appProperties.getSupportUrl())
          .socialUrl(this.appProperties.getSocialUrl())
          .unsubscribeUrl(this.appProperties.getUnsubscribeUrl())
          .companyAddress(this.appProperties.getAddressCompany())
          .build();
      });
  }

  @Override
  public void notifyPaymentCompleted(final Payments payment) {
    if (payment == null || payment.getTenant() == null) {
      return;
    }

    final String ticketPhone = payment.getParkingTicket() != null
      ? payment.getParkingTicket().getPhoneNumber()
      : null;
    final boolean includeWhatsApp = payment.getPaymentMethod() != PaymentsMethods.EFFECTIVE;

    NotificationDispatchSupport.dispatch(
      this.sendNotificationsUseCase,
      NotificationEvents.PAYMENT_COMPLETED,
      payment.getTenant().id(),
      payment.getUser(),
      ticketPhone,
      includeWhatsApp,
      this.authenticationContextGateway,
      () -> PaymentCompletedData.builder()
        .userName(NotificationDispatchSupport.resolveUserName(payment.getUser()))
        .paymentReference(resolvePaymentReference(payment))
        .paymentAmount(payment.getAmount().toPlainString())
        .paymentCurrency(this.appProperties.getCurrency())
        .paymentMethod(NotificationDisplayFormatter.formatPaymentMethod(payment.getPaymentMethod()))
        .paymentDate(NotificationDisplayFormatter.formatDateTime(payment.getPaymentDate()))
        .ctaUrl(this.appProperties.getCtaUrl())
        .companyName(this.appProperties.getCompanyName())
        .supportUrl(this.appProperties.getSupportUrl())
        .socialUrl(this.appProperties.getSocialUrl())
        .unsubscribeUrl(this.appProperties.getUnsubscribeUrl())
        .companyAddress(this.appProperties.getAddressCompany())
        .build());
  }

  private static String resolvePaymentReference(final Payments payment) {
    if (payment.getExternalPaymentId() != null && !payment.getExternalPaymentId().isBlank()) {
      return payment.getExternalPaymentId();
    }
    if (payment.getPaymentMethod() == PaymentsMethods.EFFECTIVE && payment.getId() != null) {
      return "EFF-" + payment.getId();
    }
    return null;
  }
}
