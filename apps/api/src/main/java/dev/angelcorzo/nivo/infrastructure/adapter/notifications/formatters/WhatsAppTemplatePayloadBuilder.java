package dev.angelcorzo.nivo.infrastructure.adapter.notifications.formatters;

import dev.angelcorzo.nivo.domain.model.commons.notifications.NotificationsData;
import dev.angelcorzo.nivo.domain.model.notificationtemplates.NotificationTemplates;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Builds Meta WhatsApp Cloud API positional template payloads ({@code type: "template"}) from
 * {@link NotificationTemplates} and {@link NotificationsData}.
 *
 * <p>
 * Sanitizes every text parameter to comply with Meta Cloud API error {@code 132018} constraints (no newlines, tabs,
 * more than 4 consecutive spaces, or blank values) and caps parameter length so rendered bodies stay safely under
 * Meta's 1024-character template body limit.
 */
@Component
public class WhatsAppTemplatePayloadBuilder {

  private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\{\\{\\s*([a-zA-Z0-9_]+)\\s*\\}\\}");
  private static final Pattern FORBIDDEN_WHITESPACE = Pattern.compile("[\\r\\n\\t\\f\\u000B\\u2028\\u2029]+");
  private static final Pattern MULTIPLE_SPACES = Pattern.compile(" {2,}");
  private static final String BLANK_FALLBACK = "-";
  private static final int MAX_PARAMETER_LENGTH = 256;
  private static final int MAX_TOTAL_BODY_LENGTH = 1024;

  /**
   * Builds the Meta WhatsApp Cloud API request payload for a positional template message.
   *
   * @param template
   *          active WhatsApp notification template
   * @param normalizedPhone
   *          recipient phone number normalized to E.164 digits
   * @param content
   *          structured notification payload
   * @param languageCode
   *          exact locale code approved in Meta WhatsApp Manager (e.g. {@code "es"})
   * @return JSON-serializable payload map
   */
  public Map<String, Object> buildPayload(
    final NotificationTemplates template,
    final String normalizedPhone,
    final NotificationsData content,
    final String languageCode) {
    if (template == null || template.getTemplateReference() == null || template.getTemplateReference().isBlank()) {
      throw new IllegalArgumentException("WhatsApp template reference must not be blank");
    }
    if (normalizedPhone == null || normalizedPhone.isBlank()) {
      throw new IllegalArgumentException("Normalized recipient phone must not be blank");
    }
    if (languageCode == null || languageCode.isBlank()) {
      throw new IllegalArgumentException("WhatsApp template language code must not be blank");
    }

    final List<Map<String, Object>> parameters = this.extractOrderedParameters(template.getBody(), content);

    final Map<String, Object> templateMap = new LinkedHashMap<>();
    templateMap.put("name", template.getTemplateReference().trim());
    templateMap.put("language", Map.of("code", languageCode.trim()));

    if (!parameters.isEmpty()) {
      templateMap.put("components", List.of(Map.of(
        "type", "body",
        "parameters", parameters)));
    }

    final Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("messaging_product", "whatsapp");
    payload.put("recipient_type", "individual");
    payload.put("to", normalizedPhone);
    payload.put("type", "template");
    payload.put("template", templateMap);
    return payload;
  }

  private List<Map<String, Object>> extractOrderedParameters(
    final String templateBody,
    final NotificationsData content) {
    if (templateBody == null || templateBody.isBlank()) {
      return Collections.emptyList();
    }

    final Map<String, String> dataMap = this.extractDataMap(content);
    final List<String> keys = new ArrayList<>();
    final Matcher matcher = PLACEHOLDER_PATTERN.matcher(templateBody);
    while (matcher.find()) {
      keys.add(matcher.group(1));
    }

    if (keys.isEmpty()) {
      return Collections.emptyList();
    }

    final String staticTextOnly = PLACEHOLDER_PATTERN.matcher(templateBody).replaceAll("");
    final int availableBudget = Math.max(keys.size(), MAX_TOTAL_BODY_LENGTH - staticTextOnly.length());
    final int perParamLimit = Math.min(MAX_PARAMETER_LENGTH, Math.max(1, availableBudget / keys.size()));

    final List<Map<String, Object>> parameters = new ArrayList<>(keys.size());
    for (final String key : keys) {
      final String rawValue = this.resolveValue(dataMap, key);
      final String sanitized = this.sanitize(rawValue, perParamLimit);
      parameters.add(Map.of("type", "text", "text", sanitized));
    }
    return parameters;
  }

  private Map<String, String> extractDataMap(final NotificationsData content) {
    if (content == null) {
      return Collections.emptyMap();
    }
    final Map<String, String> map = content.toMap();
    return map != null ? map : Collections.emptyMap();
  }

  private String resolveValue(final Map<String, String> dataMap, final String key) {
    final String exactMatch = dataMap.get(key);
    if (exactMatch != null) {
      return exactMatch;
    }

    for (final Map.Entry<String, String> entry : dataMap.entrySet()) {
      if (entry.getKey().equalsIgnoreCase(key)) {
        return entry.getValue();
      }
    }
    return null;
  }

  private String sanitize(final String rawValue, final int maxLength) {
    if (rawValue == null || rawValue.isBlank() || "null".equalsIgnoreCase(rawValue.trim())) {
      return BLANK_FALLBACK;
    }

    final String withoutControlWhitespace = FORBIDDEN_WHITESPACE.matcher(rawValue).replaceAll(" ");
    final String collapsed = MULTIPLE_SPACES.matcher(withoutControlWhitespace).replaceAll(" ").trim();
    if (collapsed.isEmpty()) {
      return BLANK_FALLBACK;
    }

    if (collapsed.length() > maxLength) {
      int endIndex = maxLength;
      if (endIndex > 0 && Character.isHighSurrogate(collapsed.charAt(endIndex - 1))) {
        endIndex--;
      }
      final String truncated = collapsed.substring(0, endIndex).trim();
      return truncated.isEmpty() ? BLANK_FALLBACK : truncated;
    }
    return collapsed;
  }
}
