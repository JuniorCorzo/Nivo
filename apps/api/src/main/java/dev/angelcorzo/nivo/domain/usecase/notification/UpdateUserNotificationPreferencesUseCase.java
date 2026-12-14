package dev.angelcorzo.nivo.domain.usecase.notification;

import dev.angelcorzo.nivo.domain.model.authentication.gateway.AuthenticationContextGateway;
import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationEvents;
import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationsChannel;
import dev.angelcorzo.nivo.domain.model.notificationpreferences.gateways.NotificationPreferencesRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/**
 * Toggles a specific notification event and delivery channel preference for the currently authenticated user.
 */
@RequiredArgsConstructor
public class UpdateUserNotificationPreferencesUseCase {
  private final NotificationPreferencesRepository notificationPreferencesRepository;
  private final AuthenticationContextGateway authenticationContextGateway;

  /**
   * Toggles the enabled state for the given event/channel pair for the current user.
   *
   * @param event
   *          notification event type
   * @param channel
   *          notification delivery channel
   * @return updated enabled status ({@code true} if now active)
   */
  public boolean toggleActiveStatus(NotificationEvents event, NotificationsChannel channel) {
    final UUID userId = this.authenticationContextGateway.getCurrentUserId();
    return this.notificationPreferencesRepository.toggleActiveStatus(userId, event, channel);
  }
}
