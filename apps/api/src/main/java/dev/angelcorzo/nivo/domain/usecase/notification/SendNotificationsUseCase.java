package dev.angelcorzo.nivo.domain.usecase.notification;

import dev.angelcorzo.nivo.domain.model.commons.events.EventBus;
import dev.angelcorzo.nivo.domain.model.commons.notifications.NotificationsData;
import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationEvents;
import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationsChannel;
import dev.angelcorzo.nivo.domain.model.commons.notifications.events.SendNotificationEvent;
import dev.angelcorzo.nivo.domain.model.notificationpreferences.gateways.NotificationPreferencesRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/**
 * Publishes asynchronous {@link SendNotificationEvent} messages onto the {@link EventBus} after checking per-user
 * preferences for non-transactional events.
 *
 * <p>
 * Transactional events bypass user opt-out preferences to guarantee delivery of critical security or receipt notices.
 */
@RequiredArgsConstructor
public class SendNotificationsUseCase {
  private final EventBus eventBus;
  private final NotificationPreferencesRepository notificationPreferencesRepository;

  /**
   * Dispatches a notification event on the specified channel if transactional or enabled by recipient preferences.
   *
   * @param event
   *          domain notification event type
   * @param channel
   *          target delivery channel (e.g. email, SMS)
   * @param to
   *          recipient address or phone number
   * @param content
   *          structured template payload
   * @param tenantId
   *          tenant identifier associated with the notification
   * @param actorUserId
   *          optional user ID who triggered the event
   */
  public void send(final NotificationEvents event, final NotificationsChannel channel, final String to,
    final NotificationsData content, final UUID tenantId, final UUID actorUserId) {
    this.send(event, channel, to, content, tenantId, actorUserId, null);
  }

  /**
   * Dispatches a notification event on the specified channel, checking per-user preferences by {@code recipientUserId}
   * when available so multi-channel notifications (EMAIL and WHATSAPP) resolve preferences accurately.
   */
  public void send(final NotificationEvents event, final NotificationsChannel channel, final String to,
    final NotificationsData content, final UUID tenantId, final UUID actorUserId, final UUID recipientUserId) {
    if (to == null || to.isBlank()) {
      return;
    }

    if (!this.isNotificationAllowed(event, channel, to, recipientUserId)) {
      return;
    }

    eventBus
      .publish(SendNotificationEvent.builder()
        .event(SendNotificationEvent.class.getSimpleName())
        .channel(channel)
        .notificationEvent(event)
        .content(content)
        .tenantId(tenantId)
        .actorUserId(actorUserId)
        .to(to)
        .build());
  }

  private boolean isNotificationAllowed(final NotificationEvents event, final NotificationsChannel channel,
    final String to, final UUID recipientUserId) {
    if (event.isTransactional()) {
      return true;
    }
    if (recipientUserId != null) {
      return this.notificationPreferencesRepository.isEnableByUserId(event, channel, recipientUserId);
    }
    if (channel == NotificationsChannel.WHATSAPP) {
      // notification_preferences.user_id is NOT NULL (FK to users), so walk-in guests cannot persist opt-outs yet.
      return true;
    }
    return this.notificationPreferencesRepository.isEnable(event, channel, to);
  }
}
