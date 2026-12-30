package dev.angelcorzo.nivo.domain.model.commons.notifications.gateway;

import dev.angelcorzo.nivo.domain.model.commons.notifications.NotificationsData;
import dev.angelcorzo.nivo.domain.model.notificationtemplates.NotificationTemplates;

public interface NotificationGateway {
  void sendEmail(NotificationTemplates template, String to, NotificationsData content);

  default void sendWhatsApp(NotificationTemplates template, String to, NotificationsData content) {
    throw new UnsupportedOperationException("WhatsApp notification provider is not wired yet");
  }
}
