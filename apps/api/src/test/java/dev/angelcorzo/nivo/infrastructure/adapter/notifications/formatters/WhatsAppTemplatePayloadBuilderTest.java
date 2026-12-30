package dev.angelcorzo.nivo.infrastructure.adapter.notifications.formatters;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.angelcorzo.nivo.domain.model.commons.notifications.NotificationsData;
import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationEvents;
import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationsChannel;
import dev.angelcorzo.nivo.domain.model.commons.notifications.valueobjects.TicketOpenedData;
import dev.angelcorzo.nivo.domain.model.notificationtemplates.NotificationTemplates;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("WhatsAppTemplatePayloadBuilder Tests")
class WhatsAppTemplatePayloadBuilderTest {

  private WhatsAppTemplatePayloadBuilder builder;

  @BeforeEach
  void setUp() {
    this.builder = new WhatsAppTemplatePayloadBuilder();
  }

  @Test
  @SuppressWarnings("unchecked")
  @DisplayName("Should build positional template payload in exact placeholder order")
  void shouldBuildPositionalTemplatePayload() {
    final NotificationTemplates template = NotificationTemplates.builder()
      .eventType(NotificationEvents.TICKET_OPENED)
      .channel(NotificationsChannel.WHATSAPP)
      .templateReference("nivo_ticket_opened")
      .body("Hola {{userName}}, ingreso de {{ticketSubject}} en {{companyName}} el {{createdAt}}.")
      .build();

    final NotificationsData data = TicketOpenedData.builder()
      .userName("Carlos Gómez")
      .ticketSubject("ABC123")
      .companyName("Nivo Parqueadero")
      .createdAt("23/12/2026 14:30")
      .build();

    final Map<String, Object> payload = this.builder.buildPayload(template, "573001234567", data, "es");

    assertThat(payload)
      .containsEntry("messaging_product", "whatsapp")
      .containsEntry("recipient_type", "individual")
      .containsEntry("to", "573001234567")
      .containsEntry("type", "template");

    final Map<String, Object> templateMap = (Map<String, Object>) payload.get("template");
    assertThat(templateMap).containsEntry("name", "nivo_ticket_opened");
    assertThat((Map<String, Object>) templateMap.get("language")).containsEntry("code", "es");

    final List<Map<String, Object>> components = (List<Map<String, Object>>) templateMap.get("components");
    assertThat(components).hasSize(1);
    final List<Map<String, Object>> parameters = (List<Map<String, Object>>) components.getFirst().get("parameters");
    assertThat(parameters).containsExactly(
      Map.of("type", "text", "text", "Carlos Gómez"),
      Map.of("type", "text", "text", "ABC123"),
      Map.of("type", "text", "text", "Nivo Parqueadero"),
      Map.of("type", "text", "text", "23/12/2026 14:30"));
  }

  @Test
  @SuppressWarnings("unchecked")
  @DisplayName("Should sanitize newlines, tabs, excessive spaces, and null/blank values for Meta error 132018")
  void shouldSanitizeParametersAccordingToMetaRules() {
    final NotificationTemplates template = NotificationTemplates.builder()
      .templateReference("nivo_ticket_opened")
      .body("Hola {{userName}}, placa {{ticketSubject}}, ticket {{ticketNumber}}.")
      .build();

    final NotificationsData data = TicketOpenedData.builder()
      .userName("Carlos\nGómez\t\tVIP     Extra")
      .ticketSubject("   ")
      .ticketNumber(null)
      .build();

    final Map<String, Object> payload = this.builder.buildPayload(template, "573001234567", data, "es");
    final Map<String, Object> templateMap = (Map<String, Object>) payload.get("template");
    final List<Map<String, Object>> components = (List<Map<String, Object>>) templateMap.get("components");
    final List<Map<String, Object>> parameters = (List<Map<String, Object>>) components.getFirst().get("parameters");

    assertThat(parameters).containsExactly(
      Map.of("type", "text", "text", "Carlos Gómez VIP Extra"),
      Map.of("type", "text", "text", "-"),
      Map.of("type", "text", "text", "-"));
  }

  @Test
  @SuppressWarnings("unchecked")
  @DisplayName("Should omit components key when template body has zero placeholders")
  void shouldOmitComponentsWhenNoPlaceholders() {
    final NotificationTemplates template = NotificationTemplates.builder()
      .templateReference("nivo_static_notice")
      .body("Gracias por usar Nivo.")
      .build();

    final Map<String, Object> payload = this.builder.buildPayload(template, "573001234567", null, "es");
    final Map<String, Object> templateMap = (Map<String, Object>) payload.get("template");

    assertThat(templateMap).doesNotContainKey("components");
  }

  @Test
  @SuppressWarnings("unchecked")
  @DisplayName("Should truncate overly long parameters to stay safely within Meta 1024-char total body cap")
  void shouldCapLongParametersWithinMetaBodyLimit() {
    final NotificationTemplates template = NotificationTemplates.builder()
      .templateReference("nivo_ticket_opened")
      .body("Hola {{userName}}, detalle: {{ticketDescription}}.")
      .build();

    final String hugeText = "A".repeat(1500);
    final NotificationsData data = TicketOpenedData.builder()
      .userName("Carlos")
      .ticketDescription(hugeText)
      .build();

    final Map<String, Object> payload = this.builder.buildPayload(template, "573001234567", data, "es");
    final Map<String, Object> templateMap = (Map<String, Object>) payload.get("template");
    final List<Map<String, Object>> components = (List<Map<String, Object>>) templateMap.get("components");
    final List<Map<String, Object>> parameters = (List<Map<String, Object>>) components.getFirst().get("parameters");

    final String paramValue = (String) parameters.get(1).get("text");
    assertThat(paramValue.length()).isLessThanOrEqualTo(512);
    assertThat(paramValue).isNotBlank();
  }

  @Test
  @SuppressWarnings("unchecked")
  @DisplayName("Should strip Unicode line separators and avoid splitting UTF-16 surrogate pairs on truncation")
  void shouldSanitizeUnicodeSeparatorsAndPreserveSurrogatePairs() {
    final NotificationTemplates template = NotificationTemplates.builder()
      .templateReference("nivo_ticket_opened")
      .body("Hola {{userName}}, detalle: {{ticketDescription}}.")
      .build();

    final String emojiTail = "A".repeat(255) + "\uD83D\uDE97" + "extra";
    final NotificationsData data = TicketOpenedData.builder()
      .userName("Carlos\u2028Gómez\u2029VIP")
      .ticketDescription(emojiTail)
      .build();

    final Map<String, Object> payload = this.builder.buildPayload(template, "573001234567", data, "es");
    final Map<String, Object> templateMap = (Map<String, Object>) payload.get("template");
    final List<Map<String, Object>> components = (List<Map<String, Object>>) templateMap.get("components");
    final List<Map<String, Object>> parameters = (List<Map<String, Object>>) components.getFirst().get("parameters");

    assertThat((String) parameters.get(0).get("text")).isEqualTo("Carlos Gómez VIP");
    final String truncated = (String) parameters.get(1).get("text");
    assertThat(Character.isHighSurrogate(truncated.charAt(truncated.length() - 1))).isFalse();
  }

  @Test
  @DisplayName("Should reject template with blank templateReference")
  void shouldRejectBlankTemplateReference() {
    final NotificationTemplates template = NotificationTemplates.builder()
      .templateReference("   ")
      .body("Hola {{userName}}.")
      .build();

    assertThatThrownBy(() -> this.builder.buildPayload(template, "573001234567", null, "es"))
      .isInstanceOf(IllegalArgumentException.class);
  }
}
