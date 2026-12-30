package dev.angelcorzo.nivo.infrastructure.adapter.notifications.clients;

import dev.angelcorzo.nivo.domain.model.commons.notifications.NotificationsData;
import dev.angelcorzo.nivo.domain.model.notificationtemplates.NotificationTemplates;
import dev.angelcorzo.nivo.infrastructure.adapter.notifications.enums.WhatsAppProviderType;

/**
 * Strategy interface for WhatsApp notification delivery provider clients.
 */
public interface WhatsAppProviderClient {
  WhatsAppProviderType getProviderType();

  /**
   * Dispatches a WhatsApp template notification and returns the provider message identifier (e.g. Meta {@code wamid}).
   */
  String sendWhatsApp(NotificationTemplates template, String to, NotificationsData content);
}
