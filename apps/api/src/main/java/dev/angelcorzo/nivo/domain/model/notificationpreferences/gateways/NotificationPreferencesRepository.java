package dev.angelcorzo.nivo.domain.model.notificationpreferences.gateways;

import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationEvents;
import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationsChannel;
import dev.angelcorzo.nivo.domain.model.notificationpreferences.NotificationPreferences;
import java.util.List;
import java.util.UUID;

/**
 * Persistence gateway for querying and updating user notification preferences.
 *
 * <p>
 * <strong>Layer:</strong> Domain (Gateway)
 *
 * @author Angel Corzo
 * @since 1.0.0
 */
public interface NotificationPreferencesRepository {
  /**
   * Retrieves all notification preferences configured for the given user.
   *
   * @param userId
   *          The UUID of the target user.
   * @return The list of {@link NotificationPreferences} belonging to the user.
   */
  List<NotificationPreferences> findAllByUserId(UUID userId);

  /**
   * Checks whether notifications are enabled for an event, channel, and recipient email address.
   *
   * @param event
   *          The {@link NotificationEvents} type to evaluate.
   * @param channel
   *          The {@link NotificationsChannel} to evaluate.
   * @param to
   *          The recipient email address used to resolve the user preference.
   * @return {@code true} if an enabled preference matches all criteria, {@code false} otherwise.
   */
  boolean isEnable(NotificationEvents event, NotificationsChannel channel, String to);

  /**
   * Checks whether notifications are enabled for an event, channel, and user identifier.
   *
   * <p>
   * Allows channel-independent preference checks (such as WhatsApp) when the recipient is identified by user ID rather
   * than email address.
   *
   * @param event
   *          The {@link NotificationEvents} type to evaluate.
   * @param channel
   *          The {@link NotificationsChannel} to evaluate.
   * @param userId
   *          The UUID of the target user; implementations return {@code false} when {@code null}.
   * @return {@code true} if an enabled preference matches all criteria, {@code false} otherwise.
   */
  boolean isEnableByUserId(NotificationEvents event, NotificationsChannel channel, UUID userId);

  /**
   * Toggles the enabled state of a preference identified by user, event type, and channel.
   *
   * @param userId
   *          The UUID of the target user.
   * @param event
   *          The {@link NotificationEvents} type to match.
   * @param channel
   *          The {@link NotificationsChannel} to match.
   * @return The new enabled state after toggling, or {@code false} if no preference exists.
   */
  boolean toggleActiveStatus(UUID userId, NotificationEvents event, NotificationsChannel channel);
}
