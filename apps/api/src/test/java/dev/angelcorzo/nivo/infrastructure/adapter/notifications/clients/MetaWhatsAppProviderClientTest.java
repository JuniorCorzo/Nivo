package dev.angelcorzo.nivo.infrastructure.adapter.notifications.clients;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.IOException;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.angelcorzo.nivo.domain.model.commons.notifications.NotificationsData;
import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationEvents;
import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationsChannel;
import dev.angelcorzo.nivo.domain.model.commons.notifications.valueobjects.TicketOpenedData;
import dev.angelcorzo.nivo.domain.model.notificationtemplates.NotificationTemplates;
import dev.angelcorzo.nivo.infrastructure.adapter.notifications.config.MetaWhatsAppProperties;
import dev.angelcorzo.nivo.infrastructure.adapter.notifications.enums.WhatsAppProviderType;
import dev.angelcorzo.nivo.infrastructure.adapter.notifications.exceptions.NotificationDeliveryException;
import dev.angelcorzo.nivo.infrastructure.adapter.notifications.formatters.WhatsAppTemplatePayloadBuilder;
import dev.angelcorzo.nivo.infrastructure.adapter.notifications.utils.MetaAppSecretProofGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

@DisplayName("MetaWhatsAppProviderClient Tests")
class MetaWhatsAppProviderClientTest {

  private MetaWhatsAppProperties properties;
  private MockRestServiceServer mockServer;
  private MetaWhatsAppProviderClient client;

  @BeforeEach
  void setUp() {
    this.properties = new MetaWhatsAppProperties();
    this.properties.setApiUrl("https://graph.facebook.com");
    this.properties.setApiVersion("v22.0");
    this.properties.setPhoneNumberId("106540352242922");
    this.properties.setAccessToken("test-system-token");
    this.properties.setDefaultLanguage("es");
    this.properties.setDefaultCountryCode("57");

    final RestClient.Builder builder = RestClient.builder()
      .baseUrl(this.properties.getApiUrl())
      .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + this.properties.getAccessToken())
      .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
      .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);

    this.mockServer = MockRestServiceServer.bindTo(builder).build();
    this.client = new MetaWhatsAppProviderClient(
      builder.build(),
      this.properties,
      new WhatsAppTemplatePayloadBuilder(),
      new ObjectMapper());
  }

  @Test
  @DisplayName("Should return WhatsAppProviderType.META")
  void shouldReturnMetaProviderType() {
    assertThat(this.client.getProviderType()).isEqualTo(WhatsAppProviderType.META);
  }

  @Test
  @DisplayName("Should post template message to Meta Graph API and return wamid")
  void shouldSendTemplateMessageAndReturnWamid() {
    final NotificationTemplates template = this.sampleTemplate();
    final NotificationsData data = this.sampleData();

    this.mockServer.expect(requestTo("https://graph.facebook.com/v22.0/106540352242922/messages"))
      .andExpect(method(HttpMethod.POST))
      .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer test-system-token"))
      .andExpect(content().json("""
        {
          "messaging_product": "whatsapp",
          "recipient_type": "individual",
          "to": "573001234567",
          "type": "template",
          "template": {
            "name": "nivo_ticket_opened",
            "language": { "code": "es" },
            "components": [
              {
                "type": "body",
                "parameters": [
                  { "type": "text", "text": "Carlos" },
                  { "type": "text", "text": "ABC123" }
                ]
              }
            ]
          }
        }
        """))
      .andRespond(withSuccess(
        "{\"messaging_product\":\"whatsapp\",\"messages\":[{\"id\":\"wamid.HBgMNTczMDAxMjM0NTY3\"}]}",
        MediaType.APPLICATION_JSON));

    final String messageId = this.client.sendWhatsApp(template, "300-123-4567", data);

    assertThat(messageId).isEqualTo("wamid.HBgMNTczMDAxMjM0NTY3");
    this.mockServer.verify();
  }

  @Test
  @DisplayName("Should include appsecret_proof query parameter when appSecret is configured")
  void shouldIncludeAppSecretProofWhenConfigured() {
    this.properties.setAppSecret("my-app-secret");
    final String expectedProof = MetaAppSecretProofGenerator
      .generate("test-system-token", "my-app-secret")
      .orElseThrow();

    this.mockServer.expect(requestTo(
      "https://graph.facebook.com/v22.0/106540352242922/messages?appsecret_proof=" + expectedProof))
      .andExpect(method(HttpMethod.POST))
      .andRespond(withSuccess(
        "{\"messages\":[{\"id\":\"wamid.proof123\"}]}",
        MediaType.APPLICATION_JSON));

    final String messageId = this.client.sendWhatsApp(this.sampleTemplate(), "+573001234567", this.sampleData());

    assertThat(messageId).isEqualTo("wamid.proof123");
    this.mockServer.verify();
  }

  @Test
  @DisplayName("Should fail fast as non-retryable without HTTP call when phone is invalid")
  void shouldFailFastOnInvalidPhone() {
    assertThatThrownBy(() -> this.client.sendWhatsApp(this.sampleTemplate(), "abc", this.sampleData()))
      .isInstanceOf(NotificationDeliveryException.class)
      .satisfies(ex -> {
        final NotificationDeliveryException deliveryEx = (NotificationDeliveryException) ex;
        assertThat(deliveryEx.getStatusCode()).isEqualTo(400);
        assertThat(deliveryEx.isRetryable()).isFalse();
      });

    this.mockServer.verify();
  }

  @Test
  @DisplayName("Should fail fast as non-retryable when phoneNumberId or accessToken is missing")
  void shouldFailFastWhenCredentialsMissing() {
    this.properties.setPhoneNumberId(" ");

    assertThatThrownBy(() -> this.client.sendWhatsApp(this.sampleTemplate(), "+573001234567", this.sampleData()))
      .isInstanceOf(NotificationDeliveryException.class)
      .satisfies(ex -> {
        final NotificationDeliveryException deliveryEx = (NotificationDeliveryException) ex;
        assertThat(deliveryEx.isRetryable()).isFalse();
      });

    this.mockServer.verify();
  }

  @Test
  @DisplayName("Should classify Meta HTTP 400 transient rate limit (130429 / is_transient) as retryable")
  void shouldClassifyMetaHttp400TransientAsRetryable() {
    this.mockServer.expect(requestTo("https://graph.facebook.com/v22.0/106540352242922/messages"))
      .andRespond(withBadRequest()
        .contentType(MediaType.APPLICATION_JSON)
        .body("{\"error\":{\"message\":\"Rate limit hit\",\"code\":130429,\"is_transient\":true}}"));

    assertThatThrownBy(() -> this.client.sendWhatsApp(this.sampleTemplate(), "+573001234567", this.sampleData()))
      .isInstanceOf(NotificationDeliveryException.class)
      .satisfies(ex -> {
        final NotificationDeliveryException deliveryEx = (NotificationDeliveryException) ex;
        assertThat(deliveryEx.getStatusCode()).isEqualTo(400);
        assertThat(deliveryEx.isRetryable()).isTrue();
      });
  }

  @Test
  @DisplayName("Should classify Meta HTTP 400 template error (132001) and permission error (200) as non-retryable")
  void shouldClassifyMetaPermanentErrorsAsNonRetryable() {
    this.mockServer.expect(requestTo("https://graph.facebook.com/v22.0/106540352242922/messages"))
      .andRespond(withBadRequest()
        .contentType(MediaType.APPLICATION_JSON)
        .body("{\"error\":{\"message\":\"Template does not exist\",\"code\":132001,\"is_transient\":false}}"));

    assertThatThrownBy(() -> this.client.sendWhatsApp(this.sampleTemplate(), "+573001234567", this.sampleData()))
      .isInstanceOf(NotificationDeliveryException.class)
      .satisfies(ex -> assertThat(((NotificationDeliveryException) ex).isRetryable()).isFalse());

    this.mockServer.reset();
    this.mockServer.expect(requestTo("https://graph.facebook.com/v22.0/106540352242922/messages"))
      .andRespond(withStatus(HttpStatus.FORBIDDEN)
        .contentType(MediaType.APPLICATION_JSON)
        .body("{\"error\":{\"message\":\"Permissions error\",\"code\":200,\"is_transient\":false}}"));

    assertThatThrownBy(() -> this.client.sendWhatsApp(this.sampleTemplate(), "+573001234567", this.sampleData()))
      .isInstanceOf(NotificationDeliveryException.class)
      .satisfies(ex -> assertThat(((NotificationDeliveryException) ex).isRetryable()).isFalse());
  }

  @Test
  @DisplayName("Should classify HTTP 429, 503, and transport failures as retryable")
  void shouldClassifyHttp429And503AndTransportAsRetryable() {
    this.mockServer.expect(requestTo("https://graph.facebook.com/v22.0/106540352242922/messages"))
      .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

    assertThatThrownBy(() -> this.client.sendWhatsApp(this.sampleTemplate(), "+573001234567", this.sampleData()))
      .isInstanceOf(NotificationDeliveryException.class)
      .satisfies(ex -> assertThat(((NotificationDeliveryException) ex).isRetryable()).isTrue());

    this.mockServer.reset();
    this.mockServer.expect(requestTo("https://graph.facebook.com/v22.0/106540352242922/messages"))
      .andRespond(withServerError());

    assertThatThrownBy(() -> this.client.sendWhatsApp(this.sampleTemplate(), "+573001234567", this.sampleData()))
      .isInstanceOf(NotificationDeliveryException.class)
      .satisfies(ex -> assertThat(((NotificationDeliveryException) ex).isRetryable()).isTrue());

    this.mockServer.reset();
    this.mockServer.expect(requestTo("https://graph.facebook.com/v22.0/106540352242922/messages"))
      .andRespond(request -> {
        throw new ResourceAccessException("Connection timed out");
      });

    assertThatThrownBy(() -> this.client.sendWhatsApp(this.sampleTemplate(), "+573001234567", this.sampleData()))
      .isInstanceOf(NotificationDeliveryException.class)
      .satisfies(ex -> assertThat(((NotificationDeliveryException) ex).isRetryable()).isTrue());
  }

  @Test
  @DisplayName("Should redact appsecret_proof from transport error exception message")
  void shouldRedactAppSecretProofFromTransportErrorMessage() {
    this.properties.setAppSecret("top-secret-app-key");
    final String expectedProof = MetaAppSecretProofGenerator
      .generate("test-system-token", "top-secret-app-key")
      .orElseThrow();
    final String urlWithProof = "https://graph.facebook.com/v22.0/106540352242922/messages?appsecret_proof="
      + expectedProof;

    this.mockServer.expect(requestTo(urlWithProof))
      .andRespond(request -> {
        throw new ResourceAccessException(
          "I/O error on POST request for \"" + urlWithProof + "\": timeout",
          new IOException("Connection reset while calling " + urlWithProof));
      });

    assertThatThrownBy(() -> this.client.sendWhatsApp(this.sampleTemplate(), "+573001234567", this.sampleData()))
      .isInstanceOf(NotificationDeliveryException.class)
      .satisfies(ex -> {
        final NotificationDeliveryException deliveryEx = (NotificationDeliveryException) ex;
        assertThat(deliveryEx.getStatusCode()).isEqualTo(500);
        assertThat(deliveryEx.getProviderName()).isEqualTo("META_WHATSAPP");
        assertThat(deliveryEx.isRetryable()).isTrue();
        assertThat(deliveryEx.getMessage()).doesNotContain(expectedProof);
        assertThat(deliveryEx.getMessage()).contains("appsecret_proof=[REDACTED]");
        assertThat(deliveryEx.getCause()).isNull();
      });
  }

  @Test
  @DisplayName("Should redact accessToken and formatted phone variants from API error messages")
  void shouldRedactAccessTokenAndPhoneVariantsFromErrorMessage() {
    this.mockServer.expect(requestTo("https://graph.facebook.com/v22.0/106540352242922/messages"))
      .andRespond(withBadRequest()
        .contentType(MediaType.APPLICATION_JSON)
        .body("{\"error\":{\"message\":\"Bad token test-system-token for +573001234567 and +57 300-123-4567\"}}"));

    assertThatThrownBy(() -> this.client.sendWhatsApp(this.sampleTemplate(), "+57 300-123-4567", this.sampleData()))
      .isInstanceOf(NotificationDeliveryException.class)
      .satisfies(ex -> {
        final NotificationDeliveryException deliveryEx = (NotificationDeliveryException) ex;
        assertThat(deliveryEx.getStatusCode()).isEqualTo(400);
        assertThat(deliveryEx.getProviderName()).isEqualTo("META_WHATSAPP");
        assertThat(deliveryEx.isRetryable()).isFalse();
        assertThat(deliveryEx.getMessage()).doesNotContain("test-system-token");
        assertThat(deliveryEx.getMessage()).doesNotContain("573001234567");
        assertThat(deliveryEx.getMessage()).doesNotContain("+57 300-123-4567");
        assertThat(deliveryEx.getMessage()).contains("[REDACTED]");
        assertThat(deliveryEx.getMessage()).contains("***4567");
        assertThat(deliveryEx.getCause()).isNull();
      });
  }

  private NotificationTemplates sampleTemplate() {
    return NotificationTemplates.builder()
      .eventType(NotificationEvents.TICKET_OPENED)
      .channel(NotificationsChannel.WHATSAPP)
      .templateReference("nivo_ticket_opened")
      .body("Hola {{userName}}, ingreso de {{ticketSubject}}.")
      .build();
  }

  private NotificationsData sampleData() {
    return TicketOpenedData.builder()
      .userName("Carlos")
      .ticketSubject("ABC123")
      .build();
  }
}
