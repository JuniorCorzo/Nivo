package dev.angelcorzo.nivo.infrastructure.adapter.notifications.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration properties for direct Meta WhatsApp Business Cloud API integration.
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "nivo.notification.whatsapp.meta")
public class MetaWhatsAppProperties {
  private String apiUrl = "https://graph.facebook.com";
  private String apiVersion = "v22.0";
  private String phoneNumberId = "";
  private String accessToken = "";
  private String appSecret = "";
  private String defaultLanguage = "es";
  private String defaultCountryCode = "57";
  private Integer connectTimeout = 5000;
  private Integer readTimeout = 10000;
}
