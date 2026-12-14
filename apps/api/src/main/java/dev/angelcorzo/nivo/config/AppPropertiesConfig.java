package dev.angelcorzo.nivo.config;

import dev.angelcorzo.nivo.domain.model.commons.valueobjects.AppProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Spring Boot {@link ConfigurationProperties} binding for the {@code app.*} namespace, bridging external configuration
 * into the domain {@link AppProperties} value object.
 */
@ConfigurationProperties(prefix = "app")
public class AppPropertiesConfig extends AppProperties {

  public AppPropertiesConfig(String currency, String ctaUrl, String companyName, String supportUrl, String socialUrl,
    String unsubscribeUrl, String addressCompany, boolean accountCreationEnabled) {
    super(currency, ctaUrl, companyName, supportUrl, socialUrl, unsubscribeUrl, addressCompany, accountCreationEnabled);
  }
}
