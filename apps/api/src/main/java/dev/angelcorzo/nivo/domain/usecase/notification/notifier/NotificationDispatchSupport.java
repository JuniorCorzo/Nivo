package dev.angelcorzo.nivo.domain.usecase.notification.notifier;

import dev.angelcorzo.nivo.domain.model.authentication.gateway.AuthenticationContextGateway;
import dev.angelcorzo.nivo.domain.model.commons.notifications.NotificationsData;
import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationEvents;
import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationsChannel;
import dev.angelcorzo.nivo.domain.model.users.valueobject.UserReference;
import dev.angelcorzo.nivo.domain.usecase.notification.SendNotificationsUseCase;
import java.util.UUID;
import java.util.function.Supplier;

final class NotificationDispatchSupport {
  private static final String EMPTY_GUEST_NAME = "";

  private NotificationDispatchSupport() {
    throw new UnsupportedOperationException("Utility class");
  }

  static String resolveUserName(final UserReference user) {
    if (user != null && isNonBlank(user.fullName())) {
      return user.fullName();
    }
    return EMPTY_GUEST_NAME;
  }

  static void dispatch(
    final SendNotificationsUseCase sendNotificationsUseCase,
    final NotificationEvents event,
    final UUID tenantId,
    final UserReference user,
    final String ticketPhone,
    final AuthenticationContextGateway authenticationContextGateway,
    final Supplier<NotificationsData> contentSupplier) {
    dispatch(sendNotificationsUseCase, event, tenantId, user, ticketPhone, true, authenticationContextGateway,
      contentSupplier);
  }

  static void dispatch(
    final SendNotificationsUseCase sendNotificationsUseCase,
    final NotificationEvents event,
    final UUID tenantId,
    final UserReference user,
    final String ticketPhone,
    final boolean includeWhatsApp,
    final AuthenticationContextGateway authenticationContextGateway,
    final Supplier<NotificationsData> contentSupplier) {
    if (tenantId == null) {
      return;
    }

    final String email = resolveEmail(user);
    final String phone = includeWhatsApp ? resolvePhone(ticketPhone, user) : null;
    if (email == null && phone == null) {
      return;
    }

    final UUID recipientUserId = user != null ? user.id() : null;
    final UUID actorUserId = resolveActorUserId(recipientUserId, authenticationContextGateway);
    if (actorUserId == null) {
      return;
    }

    final NotificationsData content = contentSupplier.get();
    if (email != null) {
      sendNotificationsUseCase.send(event, NotificationsChannel.EMAIL, email, content,
        tenantId, actorUserId, recipientUserId);
    }

    if (phone != null) {
      sendNotificationsUseCase.send(event, NotificationsChannel.WHATSAPP, phone, content,
        tenantId, actorUserId, recipientUserId);
    }
  }

  private static String resolveEmail(final UserReference user) {
    if (user != null && isNonBlank(user.email())) {
      return user.email();
    }
    return null;
  }

  private static String resolvePhone(final String ticketPhone, final UserReference user) {
    if (isNonBlank(ticketPhone)) {
      return ticketPhone;
    }
    if (user != null && isNonBlank(user.contactInfo())) {
      return user.contactInfo();
    }
    return null;
  }

  private static UUID resolveActorUserId(
    final UUID recipientUserId,
    final AuthenticationContextGateway authenticationContextGateway) {
    if (recipientUserId != null) {
      return recipientUserId;
    }
    try {
      return authenticationContextGateway != null
        ? authenticationContextGateway.getCurrentUserId()
        : null;
    } catch (final RuntimeException ex) {
      return null;
    }
  }

  private static boolean isNonBlank(final String value) {
    return value != null && !value.isBlank();
  }
}
