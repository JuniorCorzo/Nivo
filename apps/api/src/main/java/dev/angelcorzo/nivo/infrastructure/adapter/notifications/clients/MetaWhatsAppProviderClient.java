package dev.angelcorzo.nivo.infrastructure.adapter.notifications.clients;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.angelcorzo.nivo.domain.model.commons.notifications.NotificationsData;
import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationsChannel;
import dev.angelcorzo.nivo.domain.model.commons.notifications.exceptions.InvalidPhoneNumberException;
import dev.angelcorzo.nivo.domain.model.notificationtemplates.NotificationTemplates;
import dev.angelcorzo.nivo.infrastructure.adapter.notifications.config.MetaWhatsAppProperties;
import dev.angelcorzo.nivo.infrastructure.adapter.notifications.enums.WhatsAppProviderType;
import dev.angelcorzo.nivo.infrastructure.adapter.notifications.exceptions.NotificationDeliveryException;
import dev.angelcorzo.nivo.infrastructure.adapter.notifications.formatters.WhatsAppTemplatePayloadBuilder;
import dev.angelcorzo.nivo.infrastructure.adapter.notifications.utils.MetaAppSecretProofGenerator;
import dev.angelcorzo.nivo.infrastructure.adapter.notifications.utils.PhoneNumberNormalizer;
import dev.angelcorzo.nivo.infrastructure.adapter.notifications.utils.RecipientMaskUtils;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Meta WhatsApp Business Cloud API delivery provider client.
 *
 * <p>
 * Dispatches approved positional {@code UTILITY} template messages via
 * {@code POST https://graph.facebook.com/{apiVersion}/{phoneNumberId}/messages}.
 */
@Slf4j
@Component
public class MetaWhatsAppProviderClient implements WhatsAppProviderClient {

  private static final String PROVIDER_NAME = "META_WHATSAPP";
  private static final Pattern APP_SECRET_PROOF_PATTERN = Pattern.compile("appsecret_proof=[^&\\s\"']+");
  private static final Set<Integer> TRANSIENT_META_ERROR_CODES = Set.of(
    2,
    130429,
    131016,
    131048,
    131056,
    139103);

  private final RestClient metaWhatsAppRestClient;
  private final MetaWhatsAppProperties properties;
  private final WhatsAppTemplatePayloadBuilder payloadBuilder;
  private final ObjectMapper objectMapper;

  public MetaWhatsAppProviderClient(
    @Qualifier("metaWhatsAppRestClient") final RestClient metaWhatsAppRestClient,
    final MetaWhatsAppProperties properties,
    final WhatsAppTemplatePayloadBuilder payloadBuilder,
    final ObjectMapper objectMapper) {
    this.metaWhatsAppRestClient = metaWhatsAppRestClient;
    this.properties = properties;
    this.payloadBuilder = payloadBuilder;
    this.objectMapper = objectMapper;
  }

  @Override
  public WhatsAppProviderType getProviderType() {
    return WhatsAppProviderType.META;
  }

  @Override
  public String sendWhatsApp(
    final NotificationTemplates template,
    final String to,
    final NotificationsData content) {
    this.validateConfiguration();

    final String normalizedPhone;
    final Map<String, Object> payload;
    try {
      normalizedPhone = PhoneNumberNormalizer.normalize(to, this.properties.getDefaultCountryCode());
      payload = this.payloadBuilder.buildPayload(
        template,
        normalizedPhone,
        content,
        this.properties.getDefaultLanguage());
    } catch (final InvalidPhoneNumberException | IllegalArgumentException ex) {
      throw new NotificationDeliveryException(
        400,
        PROVIDER_NAME,
        "Invalid WhatsApp notification request: " + ex.getMessage(),
        false,
        ex);
    }

    final String maskedPhone = RecipientMaskUtils.mask(normalizedPhone, NotificationsChannel.WHATSAPP);
    final String uri = this.buildMessagesUri();

    try {
      final String responseBody = this.metaWhatsAppRestClient.post()
        .uri(uri)
        .body(payload)
        .retrieve()
        .body(String.class);

      final String messageId = this.extractMessageId(responseBody);
      log.info("Meta WhatsApp Cloud API accepted message. template={}, to={}, wamid={}",
        template.getTemplateReference(), maskedPhone, messageId);
      return messageId;
    } catch (final RestClientResponseException ex) {
      final int statusCode = ex.getStatusCode().value();
      final String responseBody = ex.getResponseBodyAsString();
      final boolean retryable = this.isRetryableMetaError(statusCode, responseBody);
      final String safeBody = this.redactSecrets(responseBody, to, normalizedPhone, maskedPhone);
      log.error("Meta WhatsApp API error. status={}, retryable={}, to={}, body={}",
        statusCode, retryable, maskedPhone, safeBody);
      throw new NotificationDeliveryException(
        statusCode,
        PROVIDER_NAME,
        "Meta WhatsApp API error " + statusCode + ": " + safeBody,
        retryable,
        null);
    } catch (final RestClientException ex) {
      final String safeMessage = this.redactSecrets(ex.getMessage(), to, normalizedPhone, maskedPhone);
      log.error("Meta WhatsApp transport error for to={}: {}", maskedPhone, safeMessage);
      throw new NotificationDeliveryException(
        500,
        PROVIDER_NAME,
        "Meta WhatsApp transport error: " + safeMessage,
        true,
        null);
    }
  }

  private void validateConfiguration() {
    if (this.properties.getPhoneNumberId() == null || this.properties.getPhoneNumberId().isBlank()) {
      throw new NotificationDeliveryException(
        500,
        PROVIDER_NAME,
        "Meta WhatsApp phoneNumberId is not configured",
        false,
        null);
    }
    if (this.properties.getAccessToken() == null || this.properties.getAccessToken().isBlank()) {
      throw new NotificationDeliveryException(
        500,
        PROVIDER_NAME,
        "Meta WhatsApp accessToken is not configured",
        false,
        null);
    }
  }

  private String buildMessagesUri() {
    final String basePath = "/" + this.properties.getApiVersion().trim()
      + "/" + this.properties.getPhoneNumberId().trim()
      + "/messages";

    final Optional<String> proof = MetaAppSecretProofGenerator.generate(
      this.properties.getAccessToken(),
      this.properties.getAppSecret());

    return proof.map(value -> basePath + "?appsecret_proof=" + value).orElse(basePath);
  }

  private String redactSecrets(
    final String text,
    final String rawPhone,
    final String normalizedPhone,
    final String maskedPhone) {
    if (text == null || text.isBlank()) {
      return "";
    }
    String sanitized = APP_SECRET_PROOF_PATTERN.matcher(text).replaceAll("appsecret_proof=[REDACTED]");
    final String token = this.properties.getAccessToken();
    if (token != null && !token.isBlank()) {
      sanitized = sanitized.replace(token, "[REDACTED]");
    }
    if (rawPhone != null && !rawPhone.isBlank()) {
      sanitized = sanitized.replace(rawPhone, maskedPhone);
      final String trimmedRaw = rawPhone.trim();
      if (!trimmedRaw.isEmpty()) {
        sanitized = sanitized.replace(trimmedRaw, maskedPhone);
      }
    }
    if (normalizedPhone != null && !normalizedPhone.isBlank()) {
      sanitized = sanitized.replace("+" + normalizedPhone, maskedPhone);
      sanitized = sanitized.replace(normalizedPhone, maskedPhone);
    }
    return sanitized;
  }

  private String extractMessageId(final String responseBody) {
    if (responseBody == null || responseBody.isBlank()) {
      return "";
    }
    try {
      final JsonNode root = this.objectMapper.readTree(responseBody);
      final JsonNode messages = root.path("messages");
      if (messages.isArray() && !messages.isEmpty()) {
        return messages.get(0).path("id").asText("");
      }
      return "";
    } catch (final Exception ex) {
      log.warn("Could not parse Meta WhatsApp response body for wamid: {}", ex.getMessage());
      return "";
    }
  }

  private boolean isRetryableMetaError(final int statusCode, final String responseBody) {
    if (statusCode == 429 || statusCode == 500 || statusCode == 502 || statusCode == 503 || statusCode == 504) {
      return true;
    }
    if (statusCode == 401 || statusCode == 403) {
      return false;
    }
    if (responseBody == null || responseBody.isBlank()) {
      return false;
    }

    try {
      final JsonNode errorNode = this.objectMapper.readTree(responseBody).path("error");
      if (errorNode.isMissingNode()) {
        return false;
      }
      if (errorNode.path("is_transient").asBoolean(false)) {
        return true;
      }
      final int code = errorNode.path("code").asInt(-1);
      return TRANSIENT_META_ERROR_CODES.contains(code);
    } catch (final Exception ex) {
      return false;
    }
  }
}
