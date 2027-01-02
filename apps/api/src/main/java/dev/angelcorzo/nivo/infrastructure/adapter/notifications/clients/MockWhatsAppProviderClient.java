package dev.angelcorzo.nivo.infrastructure.adapter.notifications.clients;

import dev.angelcorzo.nivo.domain.model.commons.notifications.NotificationsData;
import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationsChannel;
import dev.angelcorzo.nivo.domain.model.notificationtemplates.NotificationTemplates;
import dev.angelcorzo.nivo.infrastructure.adapter.notifications.enums.WhatsAppProviderType;
import dev.angelcorzo.nivo.infrastructure.adapter.notifications.utils.RecipientMaskUtils;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Local/development mock WhatsApp delivery provider that logs masked dispatches without calling Meta Graph API.
 */
@Slf4j
@Component
public class MockWhatsAppProviderClient implements WhatsAppProviderClient {

  @Override
  public WhatsAppProviderType getProviderType() {
    return WhatsAppProviderType.MOCK;
  }

  @Override
  public String sendWhatsApp(
    final NotificationTemplates template,
    final String to,
    final NotificationsData content) {
    final String maskedPhone = RecipientMaskUtils.mask(to, NotificationsChannel.WHATSAPP);
    final String templateRef = template != null ? template.getTemplateReference() : "N/A";
    final String mockMessageId = "mock-wamid-" + UUID.randomUUID();
    log.info("[MOCK WHATSAPP] Simulated send. template={}, to={}, wamid={}", templateRef, maskedPhone, mockMessageId);
    return mockMessageId;
  }
}
