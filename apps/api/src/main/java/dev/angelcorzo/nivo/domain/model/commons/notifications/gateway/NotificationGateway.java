package dev.angelcorzo.nivo.domain.model.commons.notifications.gateway;

import dev.angelcorzo.nivo.domain.model.commons.notifications.NotificationsData;
import dev.angelcorzo.nivo.domain.model.notificationtemplates.NotificationTemplates;

public interface NotificationGateway {
  void sendEmail(NotificationTemplates template, String to, NotificationsData content);

  void sendWhatsApp(NotificationTemplates template, String to, NotificationsData content);
}
