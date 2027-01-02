package dev.angelcorzo.nivo.infrastructure.adapter.notifications.clients;

import static org.assertj.core.api.Assertions.assertThat;

import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationEvents;
import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationsChannel;
import dev.angelcorzo.nivo.domain.model.commons.notifications.valueobjects.TicketOpenedData;
import dev.angelcorzo.nivo.domain.model.notificationtemplates.NotificationTemplates;
import dev.angelcorzo.nivo.infrastructure.adapter.notifications.enums.WhatsAppProviderType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("MockWhatsAppProviderClient Tests")
class MockWhatsAppProviderClientTest {

  @Test
  @DisplayName("Should return WhatsAppProviderType.MOCK and emit deterministic mock message id")
  void shouldReturnMockProviderTypeAndMockId() {
    final MockWhatsAppProviderClient client = new MockWhatsAppProviderClient();
    final NotificationTemplates template = NotificationTemplates.builder()
      .eventType(NotificationEvents.TICKET_OPENED)
      .channel(NotificationsChannel.WHATSAPP)
      .templateReference("nivo_ticket_opened")
      .body("Hola {{userName}}.")
      .build();

    assertThat(client.getProviderType()).isEqualTo(WhatsAppProviderType.MOCK);

    final String messageId = client.sendWhatsApp(template, "+573001234567",
      TicketOpenedData.builder().userName("Carlos").build());

    assertThat(messageId).startsWith("mock-wamid-");
  }
}
