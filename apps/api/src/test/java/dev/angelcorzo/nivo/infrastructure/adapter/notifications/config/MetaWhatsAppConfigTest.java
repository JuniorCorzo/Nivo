package dev.angelcorzo.nivo.infrastructure.adapter.notifications.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.context.ConfigurationPropertiesAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

@DisplayName("MetaWhatsAppConfig Tests")
class MetaWhatsAppConfigTest {

  private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
    .withConfiguration(AutoConfigurations.of(ConfigurationPropertiesAutoConfiguration.class))
    .withUserConfiguration(MetaWhatsAppProperties.class, MetaWhatsAppConfig.class);

  @Test
  @DisplayName("MetaWhatsAppProperties should expose sensible defaults")
  void shouldHaveDefaultValues() {
    final MetaWhatsAppProperties properties = new MetaWhatsAppProperties();

    assertThat(properties.getApiUrl()).isEqualTo("https://graph.facebook.com");
    assertThat(properties.getApiVersion()).isEqualTo("v22.0");
    assertThat(properties.getDefaultLanguage()).isEqualTo("es");
    assertThat(properties.getDefaultCountryCode()).isEqualTo("57");
    assertThat(properties.getConnectTimeout()).isEqualTo(5000);
    assertThat(properties.getReadTimeout()).isEqualTo(10000);
  }

  @Test
  @DisplayName("metaWhatsAppRestClient should configure base URL, Bearer header, and JSON headers")
  void shouldConfigureRestClientWithBearerAndJsonHeaders() {
    final MetaWhatsAppProperties properties = new MetaWhatsAppProperties();
    properties.setApiUrl("https://graph.facebook.com");
    properties.setAccessToken("sys-token-123");

    final MetaWhatsAppConfig config = new MetaWhatsAppConfig(properties);
    final RestClient restClient = config.metaWhatsAppRestClient();
    final RestClient.Builder builder = restClient.mutate();
    final MockRestServiceServer mockServer = MockRestServiceServer.bindTo(builder).build();
    final RestClient testClient = builder.build();

    mockServer.expect(requestTo("https://graph.facebook.com/v22.0/987654321/messages"))
      .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer sys-token-123"))
      .andExpect(header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE))
      .andExpect(header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE))
      .andRespond(withSuccess("{\"messages\":[{\"id\":\"wamid.123\"}]}", MediaType.APPLICATION_JSON));

    final String response = testClient.post()
      .uri("/v22.0/987654321/messages")
      .body("{\"messaging_product\":\"whatsapp\"}")
      .retrieve()
      .body(String.class);

    assertThat(response).contains("wamid.123");
    mockServer.verify();
  }

  @Test
  @DisplayName("Application context should bind MetaWhatsAppProperties and wire metaWhatsAppRestClient")
  void shouldWireBeansInApplicationContext() {
    this.contextRunner
      .withPropertyValues(
        "nivo.notification.whatsapp.meta.api-url=https://graph.facebook.com",
        "nivo.notification.whatsapp.meta.api-version=v23.0",
        "nivo.notification.whatsapp.meta.phone-number-id=10203040",
        "nivo.notification.whatsapp.meta.access-token=perm-token",
        "nivo.notification.whatsapp.meta.app-secret=app-sec",
        "nivo.notification.whatsapp.meta.default-language=es",
        "nivo.notification.whatsapp.meta.default-country-code=57",
        "nivo.notification.whatsapp.meta.connect-timeout=2000",
        "nivo.notification.whatsapp.meta.read-timeout=4000")
      .run(context -> {
        assertThat(context).hasBean("metaWhatsAppProperties");
        assertThat(context).hasBean("metaWhatsAppRestClient");

        final MetaWhatsAppProperties properties = context.getBean(MetaWhatsAppProperties.class);
        assertThat(properties.getApiVersion()).isEqualTo("v23.0");
        assertThat(properties.getPhoneNumberId()).isEqualTo("10203040");
        assertThat(properties.getAccessToken()).isEqualTo("perm-token");
        assertThat(properties.getAppSecret()).isEqualTo("app-sec");
        assertThat(properties.getConnectTimeout()).isEqualTo(2000);
        assertThat(properties.getReadTimeout()).isEqualTo(4000);
      });
  }
}
