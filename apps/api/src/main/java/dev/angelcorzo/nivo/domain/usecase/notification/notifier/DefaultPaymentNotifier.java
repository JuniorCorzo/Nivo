package dev.angelcorzo.nivo.domain.usecase.notification.notifier;

import dev.angelcorzo.nivo.domain.model.authentication.gateway.AuthenticationContextGateway;
import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationEvents;
import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationsChannel;
import dev.angelcorzo.nivo.domain.model.commons.notifications.valueobjects.PaymentCheckoutData;
import dev.angelcorzo.nivo.domain.model.commons.notifications.valueobjects.PaymentCompletedData;
import dev.angelcorzo.nivo.domain.model.commons.valueobjects.AppProperties;
import dev.angelcorzo.nivo.domain.model.payments.Payments;
import dev.angelcorzo.nivo.domain.usecase.notification.SendNotificationsUseCase;
import dev.angelcorzo.nivo.domain.usecase.rate.dtos.PriceDetailed;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class DefaultPaymentNotifier implements PaymentNotifier {
  private static final String DEFAULT_GUEST_NAME = "Cliente";

  private final SendNotificationsUseCase sendNotificationsUseCase;
  private final AppProperties appProperties;
  private final AuthenticationContextGateway authenticationContextGateway;

  @Override
  public void notifyPaymentCheckout(final Payments payment, final PriceDetailed priceDetailed,
    final String description) {
    if (payment == null || payment.getTenant() == null) {
      return;
    }

    final String email = this.resolveEmail(payment);
    final String phone = this.resolvePhone(payment);
    if (email == null && phone == null) {
      return;
    }

    final UUID recipientUserId = payment.getUser() != null ? payment.getUser().id() : null;
    final UUID actorUserId = this.resolveActorUserId(recipientUserId);
    if (actorUserId == null) {
      return;
    }

    final List<PaymentCheckoutData.Item> items = priceDetailed.getBreakpoint()
      .stream()
      .map(breakpoint -> PaymentCheckoutData.Item.builder()
        .name(breakpoint.concept())
        .amount(breakpoint.amount().toPlainString())
        .build())
      .toList();

    final PaymentCheckoutData content = PaymentCheckoutData.builder()
      .userName(this.resolveUserName(payment))
      .paymentReference(payment.getExternalPaymentId())
      .paymentAmount(payment.getAmount().toPlainString())
      .paymentCurrency(this.appProperties.getCurrency())
      .items(items)
      .dueDate(payment.getCheckoutExpiresAt() != null ? payment.getCheckoutExpiresAt().toString() : null)
      .ctaUrl(payment.getCheckoutUrl())
      .companyName(this.appProperties.getCompanyName())
      .supportUrl(this.appProperties.getSupportUrl())
      .socialUrl(this.appProperties.getSocialUrl())
      .unsubscribeUrl(this.appProperties.getUnsubscribeUrl())
      .companyAddress(this.appProperties.getAddressCompany())
      .build();

    if (email != null) {
      this.sendNotificationsUseCase.send(NotificationEvents.PAYMENT_CHECKOUT, NotificationsChannel.EMAIL,
        email, content, payment.getTenant().id(), actorUserId, recipientUserId);
    }

    if (phone != null) {
      this.sendNotificationsUseCase.send(NotificationEvents.PAYMENT_CHECKOUT, NotificationsChannel.WHATSAPP,
        phone, content, payment.getTenant().id(), actorUserId, recipientUserId);
    }
  }

  @Override
  public void notifyPaymentCompleted(final Payments payment) {
    if (payment == null || payment.getTenant() == null) {
      return;
    }

    final String email = this.resolveEmail(payment);
    final String phone = this.resolvePhone(payment);
    if (email == null && phone == null) {
      return;
    }

    final UUID recipientUserId = payment.getUser() != null ? payment.getUser().id() : null;
    final UUID actorUserId = this.resolveActorUserId(recipientUserId);
    if (actorUserId == null) {
      return;
    }

    final PaymentCompletedData content = PaymentCompletedData.builder()
      .userName(this.resolveUserName(payment))
      .paymentReference(payment.getExternalPaymentId())
      .paymentAmount(payment.getAmount().toPlainString())
      .paymentCurrency(this.appProperties.getCurrency())
      .paymentMethod(payment.getPaymentMethod() != null ? payment.getPaymentMethod().name() : null)
      .paymentDate(payment.getPaymentDate() != null ? payment.getPaymentDate().toString() : null)
      .ctaUrl(this.appProperties.getCtaUrl())
      .companyName(this.appProperties.getCompanyName())
      .supportUrl(this.appProperties.getSupportUrl())
      .socialUrl(this.appProperties.getSocialUrl())
      .unsubscribeUrl(this.appProperties.getUnsubscribeUrl())
      .companyAddress(this.appProperties.getAddressCompany())
      .build();

    if (email != null) {
      this.sendNotificationsUseCase.send(NotificationEvents.PAYMENT_COMPLETED, NotificationsChannel.EMAIL,
        email, content, payment.getTenant().id(), actorUserId, recipientUserId);
    }

    if (phone != null) {
      this.sendNotificationsUseCase.send(NotificationEvents.PAYMENT_COMPLETED, NotificationsChannel.WHATSAPP,
        phone, content, payment.getTenant().id(), actorUserId, recipientUserId);
    }
  }

  private String resolveUserName(final Payments payment) {
    if (payment.getUser() != null && payment.getUser().fullName() != null
      && !payment.getUser().fullName().isBlank()) {
      return payment.getUser().fullName();
    }
    return DEFAULT_GUEST_NAME;
  }

  private String resolveEmail(final Payments payment) {
    if (payment.getUser() != null && payment.getUser().email() != null && !payment.getUser().email().isBlank()) {
      return payment.getUser().email();
    }
    return null;
  }

  private String resolvePhone(final Payments payment) {
    if (payment.getParkingTicket() != null && payment.getParkingTicket().getPhoneNumber() != null
      && !payment.getParkingTicket().getPhoneNumber().isBlank()) {
      return payment.getParkingTicket().getPhoneNumber();
    }
    if (payment.getUser() != null && payment.getUser().contactInfo() != null
      && !payment.getUser().contactInfo().isBlank()) {
      return payment.getUser().contactInfo();
    }
    return null;
  }

  private UUID resolveActorUserId(final UUID recipientUserId) {
    if (recipientUserId != null) {
      return recipientUserId;
    }
    try {
      return this.authenticationContextGateway != null
        ? this.authenticationContextGateway.getCurrentUserId()
        : null;
    } catch (final RuntimeException ex) {
      return null;
    }
  }
}
