package dev.angelcorzo.nivo.infrastructure.adapter.notifications.config;

import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Spring configuration wiring the {@link RestClient} used to call Meta WhatsApp Business Cloud API.
 */
@Configuration
@RequiredArgsConstructor
public class MetaWhatsAppConfig {

  private final MetaWhatsAppProperties metaWhatsAppProperties;

  @Bean(name = "metaWhatsAppRestClient")
  public RestClient metaWhatsAppRestClient() {
    final SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
    requestFactory.setConnectTimeout(Duration.ofMillis(this.metaWhatsAppProperties.getConnectTimeout()));
    requestFactory.setReadTimeout(Duration.ofMillis(this.metaWhatsAppProperties.getReadTimeout()));

    final RestClient.Builder builder = RestClient.builder()
      .baseUrl(this.metaWhatsAppProperties.getApiUrl())
      .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
      .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
      .requestFactory(requestFactory);

    final String token = this.metaWhatsAppProperties.getAccessToken();
    if (token != null && !token.isBlank()) {
      builder.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }

    return builder.build();
  }
}
