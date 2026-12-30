package dev.angelcorzo.nivo.domain.model.commons.notifications.gateway;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.angelcorzo.nivo.domain.model.commons.exceptions.AppException;
import dev.angelcorzo.nivo.domain.model.commons.notifications.NotificationsData;
import dev.angelcorzo.nivo.domain.model.commons.notifications.exceptions.NotificationProviderNotConfiguredException;
import dev.angelcorzo.nivo.domain.model.notificationtemplates.NotificationTemplates;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("NotificationGateway Unit Tests")
class NotificationGatewayTest {

  private final NotificationGateway gateway = (template, to, content) -> {};

  @Test
  @DisplayName("Should throw NotificationProviderNotConfiguredException when WhatsApp is not wired")
  void shouldThrowCustomExceptionForUnwiredWhatsApp() {
    final NotificationTemplates template = new NotificationTemplates();
    final NotificationsData content = null;

    assertThatThrownBy(() -> this.gateway.sendWhatsApp(template, "+573001234567", content))
      .isInstanceOf(NotificationProviderNotConfiguredException.class)
      .isInstanceOf(AppException.class)
      .hasMessage("WhatsApp notification provider is not wired yet")
      .satisfies(ex -> {
        final AppException appException = (AppException) ex;
        assertThat(appException.getStatus()).isEqualTo(501);
        assertThat(appException.getCode()).isEqualTo("NOTIFICATION_PROVIDER_NOT_CONFIGURED");
      });
  }
}
