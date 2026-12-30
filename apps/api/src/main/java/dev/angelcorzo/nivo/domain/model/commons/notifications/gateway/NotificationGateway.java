package dev.angelcorzo.nivo.domain.model.commons.notifications.gateway;

import dev.angelcorzo.nivo.domain.model.commons.notifications.NotificationsData;
import dev.angelcorzo.nivo.domain.model.commons.notifications.exceptions.NotificationProviderNotConfiguredException;
import dev.angelcorzo.nivo.domain.model.notificationtemplates.NotificationTemplates;

/**
 * Output port for dispatching rendered notifications through supported delivery channels.
 *
 * <p>
 * <strong>Layer:</strong> Domain (Gateway)
 *
 * @author Angel Corzo
 * @since 1.0.0
 */
public interface NotificationGateway {
  /**
   * Sends an email notification using the given template and payload.
   *
   * @param template
   *          The {@link NotificationTemplates} definition to render and deliver.
   * @param to
   *          The recipient email address.
   * @param content
   *          The {@link NotificationsData} values used to populate the template.
   */
  void sendEmail(NotificationTemplates template, String to, NotificationsData content);

  /**
   * Sends a WhatsApp notification using the given template and payload.
   *
   * <p>
   * Implementations that do not yet integrate a WhatsApp provider inherit the default behavior and fail fast with
   * {@link NotificationProviderNotConfiguredException}.
   *
   * @param template
   *          The {@link NotificationTemplates} definition to render and deliver.
   * @param to
   *          The recipient phone number.
   * @param content
   *          The {@link NotificationsData} values used to populate the template.
   * @throws NotificationProviderNotConfiguredException
   *           If no WhatsApp provider is wired for this gateway implementation.
   */
  default void sendWhatsApp(NotificationTemplates template, String to, NotificationsData content) {
    throw new NotificationProviderNotConfiguredException("WhatsApp notification provider is not wired yet");
  }
}
